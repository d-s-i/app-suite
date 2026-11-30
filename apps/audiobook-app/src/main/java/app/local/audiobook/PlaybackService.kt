package app.local.audiobook

import android.app.*
import android.content.Intent
import android.media.MediaPlayer
import android.media.session.MediaSession
import android.media.PlaybackParams
import android.net.Uri
import android.os.IBinder
import android.os.Build
import androidx.compose.runtime.mutableStateOf

class PlaybackService : Service() {
    companion object {
        val activeBook = mutableStateOf<String?>(null)
        val playing = mutableStateOf(false)
        val chapter = mutableStateOf(0)
        val elapsed = mutableStateOf(0L)
        fun send(activity: android.content.Context, action: String, book: String? = null) {
            if (action != "open" && activeBook.value == null) return
            val intent = Intent(activity, PlaybackService::class.java).setAction(action).putExtra("book", book)
            if (Build.VERSION.SDK_INT >= 26) activity.startForegroundService(intent) else activity.startService(intent)
        }
    }
    private lateinit var catalog: BookCatalog
    private lateinit var session: MediaSession
    private var player: MediaPlayer? = null
    private var book: AudioBook? = null
    private var trackIndex = 0
    private val channelId = "audiobook-playback"
    private val ticker = android.os.Handler(mainLooper)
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
        session = MediaSession(this, "Livres audio")
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() { command("resume") }
            override fun onPause() { command("pause") }
            override fun onSkipToNext() { command("next") }
            override fun onSkipToPrevious() { command("previous") }
        })
        session.isActive = true
        ticker.post(tick)
    }
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            val action = intent?.action ?: return START_NOT_STICKY
            val id = intent.getStringExtra("book")
            if (action == "open" && id != null) {
                val found = catalog.refresh().firstOrNull { it.id == id && !it.missing }
                if (found != null) {
                    player?.release(); player = null
                    book = found; activeBook.value = id
                    openAt(found.position)
                    player?.start()
                    playing.value = true
                }
            } else command(action)
            if (book != null) updateNotification()
        } catch (_: Exception) {
            player?.release(); player = null; playing.value = false
            book?.let { catalog.save(it.copy(missing = true)) }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }
    private fun prefix(index: Int) = book!!.tracks.take(index).sumOf { it.duration }
    private fun position(): Long = prefix(trackIndex) + (player?.currentPosition?.toLong() ?: 0L)
    private fun save() { book?.let { catalog.save(it.copy(position = position())) }; elapsed.value = position() }
    private fun openAt(position: Long) {
        val b = book ?: return
        player?.release()
        val bounded = position.coerceIn(0, b.duration.coerceAtLeast(0))
        trackIndex = b.tracks.indices.lastOrNull { prefix(it) <= bounded } ?: 0
        chapter.value = trackIndex
        player = MediaPlayer().apply {
            setDataSource(this@PlaybackService, Uri.parse(b.tracks[trackIndex].uri))
            prepare()
            seekTo((bounded - prefix(trackIndex)).toInt())
            playbackParams = PlaybackParams().setSpeed(catalog.speed)
            setOnCompletionListener {
                if (trackIndex < b.tracks.lastIndex) {
                    openAt(prefix(trackIndex + 1)); player?.start(); playing.value = true
                } else { playing.value = false; save() }
                updateNotification()
            }
        }
        elapsed.value = bounded
    }
    private fun command(action: String) {
        if (book == null) return
        when (action) {
            "pause" -> { save(); player?.pause(); playing.value = false }
            "resume" -> { player?.start(); playing.value = true }
            "forward" -> { openAt(seekBy(position(), 15_000, book!!.duration)); if (playing.value) player?.start(); save() }
            "backward" -> { openAt(seekBy(position(), -15_000, book!!.duration)); if (playing.value) player?.start(); save() }
            "next" -> if (trackIndex < book!!.tracks.lastIndex) { openAt(prefix(trackIndex + 1)); if (playing.value) player?.start(); save() }
            "previous" -> if (trackIndex > 0) { openAt(prefix(trackIndex - 1)); if (playing.value) player?.start(); save() }
            "chapter" -> { val index = chapter.value.coerceIn(0, book!!.tracks.lastIndex); openAt(prefix(index)); if (playing.value) player?.start(); save() }
            "speed" -> { player?.playbackParams = PlaybackParams().setSpeed(catalog.speed); save() }
        }
    }
    private fun action(name: String): PendingIntent = PendingIntent.getService(this, name.hashCode(),
        Intent(this, PlaybackService::class.java).setAction(name), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private fun updateNotification() {
        val b = book ?: return
        val paused = !playing.value
        session.setMetadata(android.media.MediaMetadata.Builder().putString(android.media.MediaMetadata.METADATA_KEY_TITLE, b.title).build())
        session.setPlaybackState(android.media.session.PlaybackState.Builder().setActions(
            android.media.session.PlaybackState.ACTION_PLAY or android.media.session.PlaybackState.ACTION_PAUSE or
                android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT or android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS
        ).setState(if (paused) android.media.session.PlaybackState.STATE_PAUSED else android.media.session.PlaybackState.STATE_PLAYING,
            position(), catalog.speed).build())
        val notification = Notification.Builder(this, channelId).setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(b.title).setContentText(b.author)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .addAction(android.R.drawable.ic_media_previous, "Précédent", action("previous"))
            .addAction(if (paused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (paused) "Lire" else "Pause", action(if (paused) "resume" else "pause"))
            .addAction(android.R.drawable.ic_media_next, "Suivant", action("next"))
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1, 2))
            .setOngoing(!paused).build()
        startForeground(1001, notification)
    }
    override fun onDestroy() {
        ticker.removeCallbacks(tick)
        save(); player?.release(); session.release(); playing.value = false
        super.onDestroy()
    }
}
