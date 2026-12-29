package app.local.music

import android.app.Service
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.os.Binder
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.util.UnstableApi
import androidx.annotation.OptIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Owns one player/session for both music and local audiobooks. */
@OptIn(UnstableApi::class)
class MusicPlaybackService : Service() {
    internal inner class Connection : Binder() {
        val playback get() = this@MusicPlaybackService
    }

    internal val screen = MusicScreenState()
    internal val audiobookCatalog by lazy { AudiobookCatalog(this) }
    internal var activeBook by mutableStateOf<AudiobookBook?>(null)
        private set
    internal var bookPlaying by mutableStateOf(false)
        private set
    internal var bookPlayerPositionMs by mutableLongStateOf(0L)
        private set
    internal var bookPlayerSpeed by mutableFloatStateOf(1f)
        private set
    internal var bookPlayerVisible by mutableStateOf(false)
        private set
    internal var bookMessage by mutableStateOf<String?>(null)
        private set

    internal lateinit var player: ExoPlayer
        private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var controls: MusicSessionControls
    private var source: Job? = null
    private var loading = false
    private var foreground = false
    private var started = false
    private var tracks = emptyList<Track>()
    private var musicResumePositionMs = 0L
    private var currentBookTrackId: String? = null
    private var activeSource = ActiveSource.MUSIC
    private var replacingMediaItem = false
    private val ticker = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (activeBook != null && activeSource == ActiveSource.AUDIOBOOK) saveBookProgress()
            if (foreground) updateControls()
            ticker.postDelayed(this, 500)
        }
    }

    private enum class ActiveSource { MUSIC, AUDIOBOOK }

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this).build().apply {
            trackSelectionParameters = trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true).build()
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            setHandleAudioBecomingNoisy(true)
        }
        bookPlayerSpeed = audiobookCatalog.speed
        controls = MusicSessionControls(this, ::control)
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (activeSource == ActiveSource.MUSIC) screen.playbackChanged(isPlaying)
                else bookPlaying = isPlaying
            }
            override fun onPlayerError(error: PlaybackException) {
                loading = false
                if (activeSource == ActiveSource.AUDIOBOOK) {
                    bookMessage = "Impossible de lire ce chapitre."
                    saveBookProgress()
                } else screen.report("Impossible de lire ce morceau.")
                player.pause()
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && !replacingMediaItem) {
                    if (activeSource == ActiveSource.AUDIOBOOK) finishBookTrack()
                    else if (screen.ready && player.playWhenReady) advance(false)
                }
                updateControls()
            }
            override fun onEvents(player: Player, events: Player.Events) {
                if (activeSource == ActiveSource.MUSIC) musicResumePositionMs = player.currentPosition.coerceAtLeast(0)
                else if (activeBook != null && activeSource == ActiveSource.AUDIOBOOK) refreshBookPosition()
                updateControls()
            }
        })
        ticker.post(tick)
    }

    override fun onBind(intent: Intent): Binder = Connection()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.action?.let(MediaCommand::fromAction)?.let(::control)
        if (screen.selected == null && activeBook == null) stopSelf(startId)
        return START_NOT_STICKY
    }

    internal fun updateLibrary(tracks: List<Track>) { this.tracks = tracks }

    internal fun select(track: Track) {
        if (activeSource == ActiveSource.AUDIOBOOK) {
            saveBookProgress()
            val sameMusicTrack = screen.selected?.uri == track.uri
            activeBook = null
            currentBookTrackId = null
            bookPlaying = false
            bookPlayerVisible = false
            bookMessage = null
            activeSource = ActiveSource.MUSIC
            screen.select(track, player.playbackState == Player.STATE_ENDED)
            loadMusic(track, if (sameMusicTrack) musicResumePositionMs else 0L)
            return
        }
        applyMusic(screen.select(track, player.playbackState == Player.STATE_ENDED))
    }

    internal fun toggle() {
        if (activeSource == ActiveSource.AUDIOBOOK) {
            toggleBook()
            return
        }
        applyMusic(screen.toggle(player.playbackState == Player.STATE_ENDED))
    }

    internal fun previous() {
        if (activeSource == ActiveSource.AUDIOBOOK) navigateBookChapter(-1)
        else applyMusic(screen.previous(tracks, player.currentPosition))
    }

    internal fun advance(manual: Boolean = true) {
        if (activeSource == ActiveSource.AUDIOBOOK) navigateBookChapter(1)
        else applyMusic(screen.advance(tracks, manual))
    }

    internal fun playBook(book: AudiobookBook) = startBook(book)

    internal fun toggleLibraryBook(book: AudiobookBook) {
        if (activeBook?.id == book.id && player.playWhenReady) pauseBook()
        else startBook(book, openPlayer = false)
    }

    internal fun toggleBook() {
        if (activeBook == null) return
        if (player.isPlaying) pauseBook() else resumeBook()
    }

    internal fun pauseBook() {
        if (activeBook == null) return
        saveBookProgress()
        player.pause()
        bookPlaying = false
        updateControls()
    }

    internal fun resumeBook() {
        val book = activeBook ?: return
        val progress = currentBookProgress()
        val total = audiobookTotalPosition(book.tracks, progress)
        if (book.hasReachedEnd(total)) {
            loadBookTarget(book, BookPlaybackTarget(book.tracks.first().id, 0), play = true)
        } else if (enterForeground(book.title, book.author)) {
            player.play()
            bookPlaying = true
        }
        updateControls()
    }

    internal fun seekBook(totalPositionMs: Long) {
        val book = activeBook ?: return
        val wasPlaying = player.isPlaying
        val target = audiobookTarget(book.tracks, totalPositionMs)
        val atEnd = book.hasReachedEnd(totalPositionMs)
        loadBookTarget(book, target, play = wasPlaying && !atEnd)
        if (!wasPlaying || atEnd) player.pause()
        saveBookProgress()
    }

    internal fun skipBook(deltaMs: Long) {
        val book = activeBook ?: return
        seekBook(audiobookTotalPosition(book.tracks, currentBookProgress()) + deltaMs)
    }

    internal fun navigateBookChapter(direction: Int) {
        val book = activeBook ?: return
        val trackId = bookTrackId(book) ?: return
        val target = navigateAudiobookChapter(book.tracks, trackId, direction)
        loadBookTarget(book, target, play = player.isPlaying)
        if (!bookPlaying) player.pause()
        saveBookProgress()
    }

    internal fun selectBookChapter(book: AudiobookBook, trackId: String) {
        if (activeBook?.id != book.id || book.tracks.none { it.id == trackId }) return
        loadBookTarget(book, BookPlaybackTarget(trackId, 0), play = player.playWhenReady)
        saveBookProgress()
    }

    internal fun setBookSpeed(value: Float) {
        if (!isAudiobookSpeed(value)) return
        audiobookCatalog.speed = value
        bookPlayerSpeed = value
        if (activeBook != null) {
            player.playbackParameters = PlaybackParameters(value)
            saveBookProgress()
            updateControls()
        }
    }

    internal fun seekMusic(track: Track, positionMs: Long) {
        if (activeSource != ActiveSource.MUSIC || !screen.ready || screen.selected?.uri != track.uri) return
        val duration = player.duration
        if (!player.isCurrentMediaItemSeekable || duration <= 0L) return
        if (player.playbackState == Player.STATE_ENDED) player.pause()
        player.seekTo(positionMs.coerceIn(0L, duration))
    }

    internal fun currentMusicProgress(): PlaybackProgress {
        val selected = screen.selected
        return if (activeSource == ActiveSource.MUSIC) PlaybackProgress(player.currentPosition, player.duration)
        else PlaybackProgress(musicResumePositionMs, selected?.durationMs ?: 0L)
    }

    internal fun currentBookProgress(): BookProgress {
        val book = activeBook ?: return BookProgress(false, null, 0L)
        val id = bookTrackId(book)
        return BookProgress(true, id, bookTrackPosition(book, id))
    }

    // A visible reader can sample the player without saving progress or publishing the media session.
    internal fun liveBookReadingPosition(book: AudiobookBook): Long? {
        if (activeSource != ActiveSource.AUDIOBOOK || replacingMediaItem || !player.isPlaying) return null
        if (!matchesActiveBookTimeline(book)) return null
        return audiobookTotalPosition(book.tracks, currentBookProgress())
    }

    private fun matchesActiveBookTimeline(book: AudiobookBook): Boolean {
        val current = activeBook ?: return false
        return current.id == book.id && current.tracks == book.tracks
    }

    private fun bookTrackId(book: AudiobookBook): String? = currentBookTrackId ?: book.tracks.firstOrNull()?.id

    private fun bookTrackPosition(book: AudiobookBook, trackId: String?): Long {
        if (activeSource != ActiveSource.AUDIOBOOK) return bookPlayerPositionMs
        return audiobookTrackPosition(book.tracks.lastOrNull(), trackId, player.currentPosition,
            ended = !replacingMediaItem && player.playbackState == Player.STATE_ENDED)
    }

    internal fun openBookPlayer() { if (activeBook != null) bookPlayerVisible = true }
    internal fun closeBookPlayer() { bookPlayerVisible = false }
    internal fun refreshBookPosition() {
        val book = activeBook ?: return
        val progress = currentBookProgress()
        bookPlayerPositionMs = audiobookTotalPosition(book.tracks, progress)
        bookPlaying = activeSource == ActiveSource.AUDIOBOOK && player.isPlaying
    }

    private fun startBook(book: AudiobookBook, openPlayer: Boolean = true) {
        val target = audiobookOpeningTarget(book, openingBookProgress(book))
        if (activeSource == ActiveSource.MUSIC) musicResumePositionMs = player.currentPosition.coerceAtLeast(0)
        if (activeBook != null) saveBookProgress()
        source?.cancel()
        loading = false
        screen.changePlayerVisibility(false)
        screen.clearStopAfterTrack()
        screen.playbackChanged(false)
        replacingMediaItem = true
        activeSource = ActiveSource.AUDIOBOOK
        activeBook = book
        currentBookTrackId = target.trackId
        bookPlayerVisible = openPlayer
        bookMessage = null
        bookPlayerSpeed = audiobookCatalog.speed
        rememberBookTarget(book, target)
        val started = enterForeground(book.title, book.author)
        if (!started) {
            bookMessage = "Impossible de démarrer la lecture en arrière-plan."
            replacingMediaItem = false
            return
        }
        player.playbackParameters = PlaybackParameters(bookPlayerSpeed)
        player.setMediaItem(MediaItem.fromUri(bookTrackUri(book, target.trackId)))
        player.prepare()
        player.seekTo(target.trackPositionMs)
        player.play()
        bookPlaying = true
        replacingMediaItem = false
        updateControls()
    }

    private fun openingBookProgress(book: AudiobookBook): BookProgress? =
        if (activeSource == ActiveSource.AUDIOBOOK && activeBook?.id == book.id)
            currentBookProgress() else audiobookCatalog.progress(book.id)

    private fun loadBookTarget(book: AudiobookBook, target: BookPlaybackTarget, play: Boolean) {
        if (!prepareBookTargetPlayback(book, play)) return
        if (target.trackId != currentBookTrackId || activeSource != ActiveSource.AUDIOBOOK) {
            saveBookProgress()
            replacingMediaItem = true
            activeSource = ActiveSource.AUDIOBOOK
            activeBook = book
            currentBookTrackId = target.trackId
            player.stop()
            player.setMediaItem(MediaItem.fromUri(bookTrackUri(book, target.trackId)))
            player.prepare()
            player.playbackParameters = PlaybackParameters(bookPlayerSpeed)
            player.seekTo(target.trackPositionMs)
            replacingMediaItem = false
        } else {
            // A rescan can change the chapter order without changing the loaded file.
            activeBook = book
            player.seekTo(target.trackPositionMs)
        }
        rememberBookTarget(book, target)
        bookPlaying = play
        if (play) player.play() else player.pause()
        updateControls()
    }

    private fun prepareBookTargetPlayback(book: AudiobookBook, play: Boolean): Boolean {
        if (!play || enterForeground(book.title, book.author)) return true
        player.pause()
        bookPlaying = false
        return false
    }

    private fun rememberBookTarget(book: AudiobookBook, target: BookPlaybackTarget) {
        val progress = BookProgress(true, target.trackId, target.trackPositionMs)
        audiobookCatalog.saveProgress(book.id, progress)
        bookPlayerPositionMs = audiobookTotalPosition(book.tracks, progress)
    }

    private fun bookTrackUri(book: AudiobookBook, trackId: String): Uri {
        val root = requireNotNull(audiobookCatalog.rootUri) { "Audiobooks folder permission missing" }
        return DocumentsContract.buildDocumentUriUsingTree(root, trackId)
    }

    private fun finishBookTrack() {
        val book = activeBook ?: return
        val currentIndex = book.tracks.indexOfFirst { it.id == currentBookTrackId }
        if (currentIndex < 0) return
        if (currentIndex < book.tracks.lastIndex) {
            loadBookTarget(book, BookPlaybackTarget(book.tracks[currentIndex + 1].id, 0), play = true)
        } else {
            val last = book.tracks.last()
            val progress = BookProgress(true, last.id, last.durationMs)
            currentBookTrackId = last.id
            bookPlayerPositionMs = book.durationMs
            audiobookCatalog.saveProgress(book.id, progress)
            player.pause()
            bookPlaying = false
            updateControls()
        }
    }

    private fun saveBookProgress() {
        val book = activeBook ?: return
        val trackId = currentBookTrackId ?: return
        val position = bookTrackPosition(book, trackId)
        val progress = BookProgress(true, trackId, position.coerceAtMost(book.tracks.firstOrNull { it.id == trackId }?.durationMs ?: position))
        audiobookCatalog.saveProgress(book.id, progress)
        bookPlayerPositionMs = audiobookTotalPosition(book.tracks, progress)
    }

    private val mediaCommands = MediaCommandRouter(
        music = MediaCommandTarget(::resumeMusicFromSession, {
            screen.cancelAutoPlay()
            player.pause()
        }, ::previous, { advance() }),
        book = MediaCommandTarget(::resumeBook, ::pauseBook, { navigateBookChapter(-1) }, { navigateBookChapter(1) }),
        bookAction = ::controlBookCard,
    )

    private fun controlBookCard(command: MediaCommand) {
        when (command) {
            MediaCommand.BOOK_BACK -> skipBook(-15_000)
            MediaCommand.BOOK_FORWARD -> skipBook(15_000)
            MediaCommand.BOOK_SPEED -> setBookSpeed(nextAudiobookSpeed(bookPlayerSpeed))
            else -> Unit
        }
    }

    private fun control(command: MediaCommand) {
        mediaCommands.dispatch(command, bookActive = activeSource == ActiveSource.AUDIOBOOK && activeBook != null)
    }

    private fun resumeMusicFromSession() {
        if (!screen.ready) return
        if (player.playbackState == Player.STATE_ENDED) applyMusic(TransportCommand.Restart)
        else if (!player.playWhenReady) applyMusic(TransportCommand.Play)
    }

    private fun applyMusic(command: TransportCommand<Track>) {
        when (command) {
            TransportCommand.None -> Unit
            TransportCommand.Play -> playSelectedMusic()
            TransportCommand.Pause -> player.pause()
            TransportCommand.Restart -> restartSelectedMusic()
            is TransportCommand.Load -> loadMusic(command.track)
        }
    }

    private fun playSelectedMusic() {
        if (activeSource == ActiveSource.MUSIC) {
            if (enterForeground()) player.play()
        } else {
            screen.selected?.let { loadMusic(it, musicResumePositionMs) }
        }
    }

    private fun restartSelectedMusic() {
        if (!enterForeground()) return
        player.seekTo(0)
        player.play()
    }

    private fun loadMusic(track: Track, startPositionMs: Long = 0L) {
        if (activeBook != null) saveBookProgress()
        activeSource = ActiveSource.MUSIC
        activeBook = null
        currentBookTrackId = null
        bookPlaying = false
        bookPlayerVisible = false
        bookMessage = null
        screen.playbackChanged(false)
        musicResumePositionMs = startPositionMs.coerceAtLeast(0)
        player.playbackParameters = PlaybackParameters(1f)
        screen.requestLoad(track)
        loading = true
        if (!enterForeground(track.title, track.artist)) { loading = false; return }
        source?.cancel()
        source = scope.launch {
            MusicSourceLoader(contentResolver, cacheDir).load(track, player, onReset = { screen.report(null) },
                onReady = { loading = false; player.seekTo(musicResumePositionMs); screen.prepared() },
                autoPlay = { screen.autoPlay }, report = { message ->
                    screen.report(message)
                    loading = false
                    updateControls()
                })
        }
    }

    private fun enterForeground(): Boolean {
        val track = screen.selected ?: return false
        return enterForeground(track.title, track.artist)
    }

    private fun enterForeground(title: String, artist: String?): Boolean {
        if (foreground) return true
        return try {
            if (!started) {
                startService(Intent(this, MusicPlaybackService::class.java))
                started = true
            }
            startForeground(MusicSessionControls.NOTIFICATION,
                controls.notification(title, artist, true, previousLabel(), nextLabel()))
            foreground = true
            true
        } catch (_: IllegalStateException) {
            if (activeSource == ActiveSource.AUDIOBOOK) bookMessage = "Impossible de démarrer la lecture en arrière-plan."
            else screen.report("Impossible de démarrer la lecture en arrière-plan.")
            false
        }
    }

    private fun previousLabel() = if (activeSource == ActiveSource.AUDIOBOOK) "Chapitre précédent" else "Précédent"
    private fun nextLabel() = if (activeSource == ActiveSource.AUDIOBOOK) "Chapitre suivant" else "Suivant"

    private fun updateControls() {
        when (activeSource) {
            ActiveSource.AUDIOBOOK -> activeBook?.let(::updateBookControls)
            ActiveSource.MUSIC -> screen.selected?.let(::updateMusicControls)
        }
    }

    private fun playerIsEngaged(): Boolean =
        player.playWhenReady && player.playbackState in Player.STATE_BUFFERING..Player.STATE_READY

    private fun updateBookControls(book: AudiobookBook) {
        val trackTitle = book.tracks.firstOrNull { it.id == currentBookTrackId }?.chapterLabel
        val active = playerIsEngaged()
        controls.update(book.title, trackTitle ?: book.author, book.durationMs, player, active, loading,
            bookPlayerSpeed, previousLabel(), nextLabel(), positionMs = bookPlayerPositionMs, book = true)
        detachIdleForeground(active)
    }

    private fun updateMusicControls(track: Track) {
        val active = loading || playerIsEngaged()
        controls.update(track.title, track.artist, player.duration.coerceAtLeast(track.durationMs), player, active, loading,
            1f, previousLabel(), nextLabel())
        musicResumePositionMs = player.currentPosition.coerceAtLeast(0)
        detachIdleForeground(active)
    }

    private fun detachIdleForeground(active: Boolean) {
        if (foreground && !active) {
            stopForeground(STOP_FOREGROUND_DETACH)
            foreground = false
        }
    }

    override fun onDestroy() {
        ticker.removeCallbacks(tick)
        if (activeBook != null) saveBookProgress()
        scope.cancel()
        player.release()
        controls.release()
        super.onDestroy()
    }
}
