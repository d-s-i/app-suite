package app.local.audiobook

import android.app.*
import android.content.Intent
import android.media.session.MediaSession
import android.net.Uri
import android.os.IBinder
import androidx.annotation.OptIn as AndroidXOptIn
import androidx.compose.runtime.mutableStateOf
import androidx.media3.common.MediaItem
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer

@AndroidXOptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
class PlaybackService : Service() {
    companion object {
        val activeBook = mutableStateOf<String?>(null)
        val playing = mutableStateOf(false)
        val chapter = mutableStateOf(0)
        val elapsed = mutableStateOf(0L)
        val embeddedChapters = mutableStateOf<List<EmbeddedChapter>>(emptyList())
        fun send(activity: android.content.Context, action: String, book: String? = null, positionMs: Long? = null) {
            if (!acceptsPlaybackRequest(action, book, activeBook.value)) return
            val intent = Intent(activity, PlaybackService::class.java).setAction(action).putExtra("book", book)
            positionMs?.let { intent.putExtra("position", it) }
            activity.startForegroundService(intent)
        }
    }
    private lateinit var catalog: BookCatalog
    private lateinit var session: MediaSession
    private lateinit var player: ExoPlayer
    private var book: AudioBook? = null
    private var trackIndex = 0
    private var atEnd = false
    private val channelId = "audiobook-playback"
    private val ticker = android.os.Handler(android.os.Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (playing.value) {
                try { save() } catch (_: Exception) { playing.value = false }
            }
            ticker.postDelayed(this, 500)
        }
    }

    override fun onCreate() {
        super.onCreate()
        catalog = BookCatalog(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channelId, "Lecture de livres audio", NotificationManager.IMPORTANCE_LOW))
        player = ExoPlayer.Builder(this).build().apply {
            addListener(object : Player.Listener {
                override fun onTracksChanged(tracks: Tracks) {
                    tracks.groups.forEach { group ->
                        (0 until group.length).forEach { index -> group.getTrackFormat(index).metadata?.let(::acceptMetadata) }
                    }
                }
                override fun onMetadata(metadata: Metadata) { acceptMetadata(metadata) }
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_ENDED) finishTrack()
                }
            })
        }
        session = MediaSession(this, getString(R.string.audiobooks_app_name))
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() { controlFromSession("resume") }
            override fun onPause() { controlFromSession("pause") }
            override fun onSkipToNext() { controlFromSession("next") }
            override fun onSkipToPrevious() { controlFromSession("previous") }
        })
        session.isActive = true
        ticker.post(tick)
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            val action = intent?.action ?: return START_NOT_STICKY
            val id = intent.getStringExtra("book")
            dispatch(action, id, intent.getLongExtra("position", -1L))
            syncStartedService()
        } catch (_: Exception) {
            recoverFailedStart()
        }
        return START_NOT_STICKY
    }

    private fun syncStartedService() {
        if (book == null) stopSelf() else updateNotification()
    }

    private fun recoverFailedStart() {
        player.stop()
        playing.value = false
        book?.let { failed ->
            val saved = catalog.all().firstOrNull { it.id == failed.id } ?: failed
            catalog.save(saved.copy(missing = true))
        }
        // Recovery already persisted the book; teardown must not save the stale playback state.
        book = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    private fun dispatch(action: String, id: String?, position: Long) {
        if (action == "open" && id != null) openBook(id) else command(action, position)
    }

    private fun openBook(id: String) {
        val available = catalog.availableBook(id) ?: return
        val opening = PlaybackTransitions.opening(listOf(available), id) ?: return
        if (book != null) save()
        // Clear without attributing ExoPlayer's zero-position end event to the old book.
        book = null
        player.clearMediaItems()
        trackIndex = 0
        book = opening.book
        activeBook.value = id
        embeddedChapters.value = emptyList()
        openAt(opening.startMs)
        player.play()
        playing.value = true
    }

    private fun finishTrack() {
        when (val completion = PlaybackTransitions.trackCompleted(book, trackIndex)) {
            PlaybackTransitions.TrackCompletion.NoActiveBook -> return
            is PlaybackTransitions.TrackCompletion.Advance -> {
                openAt(completion.startMs)
                player.play()
                playing.value = true
            }
            PlaybackTransitions.TrackCompletion.CompleteBook -> {
                atEnd = true
                playing.value = false
                save()
            }
        }
        updateNotification()
    }

    private fun acceptMetadata(metadata: Metadata) {
        if (book?.folder != false) return
        val found = embeddedChapters(metadata)
        if (found.isNotEmpty()) {
            embeddedChapters.value = (embeddedChapters.value + found).distinctBy { it.startMs }.sortedBy { it.startMs }
            chapter.value = embeddedChapterAt(embeddedChapters.value, position())
        }
    }
    private fun prefix(index: Int) = trackStartMs(book!!, index)
    private fun position(): Long = if (atEnd) book?.duration ?: 0L
        else prefix(trackIndex) + player.currentPosition.coerceAtLeast(0)
    private fun save() {
        val current = position()
        book?.let { catalog.savePosition(it.id, current) }
        elapsed.value = current
        if (book?.folder == false && embeddedChapters.value.isNotEmpty()) {
            chapter.value = embeddedChapterAt(embeddedChapters.value, elapsed.value)
        }
    }
    private fun openAt(position: Long) {
        val b = book ?: return
        val target = planBookSeek(b, position)
        atEnd = target.atEnd
        loadTrack(b, target.trackIndex)
        chapter.value = trackIndex
        player.playbackParameters = PlaybackParameters(catalog.speed)
        player.seekTo(target.trackOffset)
        elapsed.value = target.position
    }

    private fun loadTrack(book: AudioBook, index: Int) {
        if (trackIndex == index && player.mediaItemCount != 0) return
        trackIndex = index
        player.setMediaItem(MediaItem.fromUri(Uri.parse(book.tracks[trackIndex].uri)))
        player.prepare()
    }

    private fun controlFromSession(action: String) {
        command(action)
        updateNotification() // System media controls invoke the session directly, not onStartCommand.
    }
    private val controls: Map<String, (AudioBook, Long) -> Unit> = mapOf(
        "seek" to { b, ms -> seekTo(ms, b.duration) },
        "pause" to { _, _ -> pausePlayback() },
        "resume" to { _, _ -> resumePlayback() },
        "forward" to { b, _ -> skipPlayback(15_000, b.duration) },
        "backward" to { b, _ -> skipPlayback(-15_000, b.duration) },
        "next" to { b, _ -> navigateChapter("next", b) },
        "previous" to { b, _ -> navigateChapter("previous", b) },
        "chapter" to { b, _ -> navigateChapter("chapter", b) },
        "speed" to { _, _ ->
            player.playbackParameters = PlaybackParameters(catalog.speed)
            save()
        },
    )

    private fun command(action: String, positionMs: Long = -1L) {
        val b = book ?: return
        controls[action]?.invoke(b, positionMs)
    }

    private fun pausePlayback() {
        save()
        player.pause()
        playing.value = false
    }

    private fun resumePlayback() {
        if (atEnd) openAt(0)
        player.play()
        playing.value = true
    }

    private fun skipPlayback(delta: Long, duration: Long) {
        openAt(seekBy(position(), delta, duration))
        save()
    }
    private fun seekTo(positionMs: Long, duration: Long) {
        if (positionMs < 0) return
        openAt(positionMs.coerceAtMost(duration))
        restorePlaybackAfterSeek()
        save()
    }

    private fun restorePlaybackAfterSeek() {
        when (PlaybackTransitions.afterSeek(atEnd, playing.value)) {
            PlaybackTransitions.AfterSeek.Pause -> {
                player.pause()
                playing.value = false
            }
            PlaybackTransitions.AfterSeek.Continue -> player.play()
            PlaybackTransitions.AfterSeek.StayPaused -> Unit
        }
    }

    private fun navigateChapter(action: String, b: AudioBook) {
        chapterSeekPosition(b, embeddedChapters.value, action, chapter.value, trackIndex, ::position)?.let(::openAt)
        if (playing.value) player.play()
        save()
    }

    private fun action(name: String): PendingIntent = PendingIntent.getService(this, name.hashCode(),
        Intent(this, PlaybackService::class.java).setAction(name), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private enum class MediaControl(val state: Int, val icon: Int, val label: String, val action: String) {
        Play(android.media.session.PlaybackState.STATE_PAUSED, android.R.drawable.ic_media_play, "Lire", "resume"),
        Pause(android.media.session.PlaybackState.STATE_PLAYING, android.R.drawable.ic_media_pause, "Pause", "pause"),
    }

    private fun updateNotification() {
        val b = book ?: return
        val control = if (playing.value) MediaControl.Pause else MediaControl.Play
        updateMediaSession(b, control)
        startForeground(1001, playbackNotification(b, control))
    }

    private fun updateMediaSession(b: AudioBook, control: MediaControl) {
        session.setMetadata(android.media.MediaMetadata.Builder().putString(android.media.MediaMetadata.METADATA_KEY_TITLE, b.title).build())
        session.setPlaybackState(android.media.session.PlaybackState.Builder().setActions(
            android.media.session.PlaybackState.ACTION_PLAY or android.media.session.PlaybackState.ACTION_PAUSE or
                android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT or android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS
        ).setState(control.state, position(), catalog.speed).build())
    }

    private fun playbackNotification(b: AudioBook, control: MediaControl): Notification =
        Notification.Builder(this, channelId).setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(b.title).setContentText(b.author)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .addAction(android.R.drawable.ic_media_previous, "Précédent", action("previous"))
            .addAction(control.icon, control.label, action(control.action))
            .addAction(android.R.drawable.ic_media_next, "Suivant", action("next"))
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1, 2))
            .setOngoing(control == MediaControl.Pause).build()

    override fun onDestroy() {
        ticker.removeCallbacks(tick)
        if (book != null) save()
        player.release(); session.release(); playing.value = false
        activeBook.value = null; embeddedChapters.value = emptyList()
        super.onDestroy()
    }
}
