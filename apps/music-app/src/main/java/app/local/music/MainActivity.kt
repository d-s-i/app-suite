package app.local.music

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import app.suite.design.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    internal lateinit var player: ExoPlayer
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build().apply { trackSelectionParameters =
            trackSelectionParameters.buildUpon().setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_VIDEO, true).build()
        }
        setContent { SuiteTheme { MusicScreen() } }
    }

    private var libraryRefresh by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        libraryRefresh++
    }

    override fun onStop() {
        player.pause()
        super.onStop()
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }

    @Composable
    private fun MusicScreen() {
        val screen = remember { MusicScreenState() }
        val library = rememberMusicLibrary(contentResolver, libraryRefresh, screen::report)
        val tracks by rememberUpdatedState(library.tracks)
        fun apply(command: TransportCommand<Track>) {
            when (command) {
                TransportCommand.None -> Unit
                TransportCommand.Play -> player.play()
                TransportCommand.Pause -> player.pause()
                TransportCommand.Restart -> { player.seekTo(0); player.play() }
                is TransportCommand.Load -> screen.requestLoad(command.track)
            }
        }
        fun advance(manual: Boolean) {
            apply(screen.advance(tracks, manual))
        }
        DisposableEffect(player) {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) { screen.playbackChanged(isPlaying) }
                override fun onPlayerError(error: PlaybackException) { screen.report("Impossible de lire ce morceau.") }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState != Player.STATE_ENDED || !screen.ready || !player.playWhenReady) return
                    advance(manual = false)
                }
            }
            player.addListener(listener)
            onDispose { player.removeListener(listener) }
        }
        val sourceLoader = remember { MusicSourceLoader(contentResolver, cacheDir) }
        LaunchedEffect(screen.selected) {
            val track = screen.selected ?: return@LaunchedEffect
            screen.preparing()
            sourceLoader.load(track, player, onReset = { screen.report(null) }, onReady = screen::prepared,
                autoPlay = { screen.autoPlay }, report = screen::report)
        }
        LaunchedEffect(screen.addedNotice) {
            if (screen.addedNotice != 0) {
                delay(3_000)
                screen.dismissNotice()
            }
        }
        BackHandler(screen.handlesBack, onBack = screen::back)
        val progress = rememberPlaybackProgress(player, screen.selected)
        MusicView(tracks, library.loaded, screen.selected, screen.playing, screen.ready, library.message ?: screen.message, library.chooseFolder, {
            apply(screen.select(it, player.playbackState == Player.STATE_ENDED))
        }, {
            apply(screen.toggle(player.playbackState == Player.STATE_ENDED))
        }, screen.entries, screen.showQueue, screen::changeQueueVisibility, screen::enqueue, screen::move,
            screen.mode, screen::changeMode, screen.shuffle, screen::toggleShuffle,
            screen.showPlayer, screen::changePlayerVisibility, progress,
            screen.trackActions, screen::changeTrackActions, screen.addedNotice != 0, screen::dismissNotice, {
                if (screen.ready && screen.selected != null) apply(screen.previous(tracks, player.currentPosition))
            }, { advance(manual = true) })
    }

}

@Composable
internal fun MusicView(tracks: List<Track>, loaded: Boolean, selected: Track?, playing: Boolean, ready: Boolean,
    message: String?, chooseFolder: (() -> Unit)?, select: (Track) -> Unit, toggle: () -> Unit,
    entries: List<QueueEntry<Track>>, showQueue: Boolean, setShowQueue: (Boolean) -> Unit,
    enqueue: (Track) -> Unit, move: (Int, Int) -> Unit,
    mode: PlaybackMode, setMode: (PlaybackMode) -> Unit, shuffle: Boolean, toggleShuffle: () -> Unit,
    showPlayer: Boolean, setShowPlayer: (Boolean) -> Unit, progress: PlaybackProgress,
    trackActions: Track?, setTrackActions: (Track?) -> Unit, showAddedNotice: Boolean, dismissNotice: () -> Unit,
    previous: () -> Unit, next: () -> Unit) {
    val colors = SuiteColors.current()
    Box(Modifier.fillMaxSize().background(colors.Background).systemBarsPadding()) {
        Box(if (showQueue || trackActions != null) Modifier.matchParentSize().clearAndSetSemantics {}
            else Modifier.matchParentSize()) {
            MusicLibraryScreen(tracks, loaded, selected, playing, ready, message, chooseFolder, select, toggle,
                shuffle, toggleShuffle, showPlayer, progress, setTrackActions,
                showAddedNotice && !showQueue && trackActions == null,
                { dismissNotice(); setShowQueue(true) }, { setShowPlayer(true) })
            MusicPlayerOverlay(showPlayer, selected, playing, ready, progress, { setShowPlayer(false) },
                { setShowQueue(true) }, toggle, mode, setMode, shuffle, toggleShuffle, previous, next)
        }
        MusicPanel(visible = showQueue, expandable = true, dismiss = { setShowQueue(false) }) {
                QueueView(entries, selected?.takeIf { ready }, if (showPlayer) "Retour au lecteur" else "Bibliothèque",
                    { setShowQueue(false) }, move, playing, toggle)
        }
        TrackActionsPanel(trackActions, { setTrackActions(null) }, enqueue, { setShowQueue(true) })
    }
}

@Composable
private fun rememberPlaybackProgress(player: Player, selected: Track?): PlaybackProgress {
    var progress by remember { mutableStateOf(PlaybackProgress(0, 0)) }
    LaunchedEffect(selected) {
        if (selected == null) return@LaunchedEffect
        while (true) {
            progress = withContext(Dispatchers.Main.immediate) {
                PlaybackProgress(player.currentPosition, player.duration)
            }
            delay(250)
        }
    }
    return progress
}

@Composable
private fun BoxScope.MusicPlayerOverlay(visible: Boolean, track: Track?, playing: Boolean, ready: Boolean,
    progress: PlaybackProgress, back: () -> Unit, openQueue: () -> Unit, toggle: () -> Unit,
    mode: PlaybackMode, setMode: (PlaybackMode) -> Unit, shuffle: Boolean, toggleShuffle: () -> Unit,
    previous: () -> Unit, next: () -> Unit) {
    AnimatedVisibility(visible && track != null, enter = fadeIn(tween(300)), exit = fadeOut(tween(240))) {
        if (track != null) {
            NowPlayingView(track, playing, ready, progress, back, openQueue, toggle,
                mode, setMode, shuffle, toggleShuffle, previous, next)
        }
    }
}

@Composable
private fun BoxScope.TrackActionsPanel(trackActions: Track?, dismiss: () -> Unit, enqueue: (Track) -> Unit,
    openQueue: () -> Unit) {
    var lastActionTrack by remember { mutableStateOf<Track?>(null) }
    SideEffect { if (trackActions != null) lastActionTrack = trackActions }
    MusicPanel(visible = trackActions != null, expandable = false, dismiss = dismiss) {
        val track = trackActions ?: lastActionTrack
        if (track != null) {
            TrackActions(track, { enqueue(track); dismiss() }, { dismiss(); openQueue() })
        }
    }
}
