package app.local.music

import android.app.Service
import android.content.Intent
import android.os.Binder
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Owns playback and the manual queue independently of the visible activity. */
class MusicPlaybackService : Service() {
    internal inner class Connection : Binder() {
        val playback get() = this@MusicPlaybackService
    }

    internal val screen = MusicScreenState()
    internal lateinit var player: ExoPlayer
        private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var controls: MusicSessionControls
    private var source: Job? = null
    private var loading = false
    private var foreground = false
    private var started = false
    private var tracks = emptyList<Track>()

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this).build().apply {
            trackSelectionParameters = trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true).build()
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            setHandleAudioBecomingNoisy(true)
        }
        controls = MusicSessionControls(this, ::control)
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) = screen.playbackChanged(isPlaying)
            override fun onPlayerError(error: PlaybackException) {
                loading = false
                screen.report("Impossible de lire ce morceau.")
                player.pause()
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && screen.ready && player.playWhenReady) advance(false)
            }
            override fun onEvents(player: Player, events: Player.Events) = updateControls()
        })
    }

    override fun onBind(intent: Intent): Binder = Connection()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.action?.let(::control)
        if (screen.selected == null) stopSelf(startId)
        return START_NOT_STICKY
    }

    internal fun updateLibrary(tracks: List<Track>) { this.tracks = tracks }
    internal fun select(track: Track) = apply(screen.select(track, player.playbackState == Player.STATE_ENDED))
    internal fun toggle() = apply(screen.toggle(player.playbackState == Player.STATE_ENDED))
    internal fun previous() = apply(screen.previous(tracks, player.currentPosition))
    internal fun advance(manual: Boolean = true) = apply(screen.advance(tracks, manual))

    private fun control(action: String) {
        when (action) {
            MusicSessionControls.PLAY -> if (screen.ready) {
                if (player.playbackState == Player.STATE_ENDED) apply(TransportCommand.Restart)
                else if (!player.playWhenReady) apply(TransportCommand.Play)
            }
            MusicSessionControls.PAUSE -> {
                screen.cancelAutoPlay()
                player.pause()
            }
            MusicSessionControls.PREVIOUS -> previous()
            MusicSessionControls.NEXT -> advance()
        }
    }

    private fun apply(command: TransportCommand<Track>) {
        when (command) {
            TransportCommand.None -> Unit
            TransportCommand.Play -> if (enterForeground()) player.play()
            TransportCommand.Pause -> player.pause()
            TransportCommand.Restart -> if (enterForeground()) { player.seekTo(0); player.play() }
            is TransportCommand.Load -> load(command.track)
        }
    }

    private fun load(track: Track) {
        screen.requestLoad(track)
        loading = true
        if (!enterForeground()) { loading = false; return }
        source?.cancel()
        source = scope.launch {
            MusicSourceLoader(contentResolver, cacheDir).load(track, player, onReset = { screen.report(null) },
                onReady = { loading = false; screen.prepared() }, autoPlay = { screen.autoPlay }, report = {
                    screen.report(it)
                    if (it != null) { loading = false; updateControls() }
                })
        }
    }

    private fun enterForeground(): Boolean {
        if (foreground) return true
        val track = screen.selected ?: return false
        return try {
            if (!started) {
                startService(Intent(this, MusicPlaybackService::class.java))
                started = true
            }
            startForeground(MusicSessionControls.NOTIFICATION, controls.notification(track, playing = true))
            foreground = true
            true
        } catch (_: IllegalStateException) {
            screen.report("Impossible de démarrer la lecture en arrière-plan.")
            false
        }
    }

    private fun updateControls() {
        val track = screen.selected ?: return
        val active = loading || (player.playWhenReady && player.playbackState in Player.STATE_BUFFERING..Player.STATE_READY)
        controls.update(track, player, active, loading)
        if (foreground && !active) {
            stopForeground(STOP_FOREGROUND_DETACH)
            foreground = false
        }
    }

    override fun onDestroy() {
        scope.cancel()
        player.release()
        controls.release()
        super.onDestroy()
    }
}
