package app.local.music

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.os.Handler
import android.os.Looper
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
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.exoplayer.ExoPlayer
import app.suite.design.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var playback by mutableStateOf<MusicPlaybackService?>(null)
    internal val player: ExoPlayer get() = checkNotNull(playback).player
    internal val playbackService: MusicPlaybackService get() = checkNotNull(playback)
    private var libraryRefresh by mutableIntStateOf(0)
    private var bound = false
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            playback = (binder as MusicPlaybackService.Connection).playback
        }
        override fun onServiceDisconnected(name: ComponentName) { playback = null }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bound = bindService(Intent(this, MusicPlaybackService::class.java), connection, Context.BIND_AUTO_CREATE)
        setContent { SuiteTheme { playback?.let { MusicScreen(it) } } }
    }

    override fun onResume() {
        super.onResume()
        libraryRefresh++
    }

    override fun onDestroy() {
        if (bound) unbindService(connection)
        super.onDestroy()
    }

    @Composable
    private fun MusicScreen(playback: MusicPlaybackService) {
        val screen = playback.screen
        val library = rememberMusicLibrary(contentResolver, libraryRefresh, screen::report)
        val preference = remember { LibrarySortPreference(this) }
        var sort by remember { mutableStateOf(preference.load()) }
        val tracks = remember(library.tracks, sort) { sort.order(library.tracks) }
        SideEffect { if (library.loaded) playback.updateLibrary(tracks) }
        LaunchedEffect(screen.addedNotice) {
            if (screen.addedNotice != 0) {
                delay(3_000)
                screen.dismissNotice()
            }
        }
        BackHandler(screen.handlesBack, onBack = screen::back)

        val catalog = playback.audiobookCatalog
        val navigation = remember { FlowNavigationState() }
        val bookLibrary = rememberAudiobookLibrary(contentResolver, catalog,
            navigation.section == FlowSection.AUDIOBOOKS, libraryRefresh)
        val books = bookLibrary.books

        val progress = rememberPlaybackProgress(playback, screen.selected)
        val activeBook = playback.activeBook
        val activeProgress = activeBook?.let { playback.currentBookProgress() }
        val playerBook = navigation.readerBook(books, activeBook, playback.bookPlayerVisible)
        val closeBook = { navigation.closeBook(); playback.closeBookPlayer() }
        BackHandler(playerBook != null, onBack = closeBook)
        val reader: (@Composable () -> Unit)? = playerBook?.let { book ->
            { BookReadingView(book, playback, closeBook) }
        }
        val miniPlayer: (@Composable () -> Unit)? = activeBook?.let { book ->
            { AudiobookMiniPlayer(book, activeProgress, playback.bookPlayerPositionMs,
                playback.bookPlaying, playback::openBookPlayer, playback::toggleBook) }
        }
        FlowShell(navigation.section, readerContent = reader, onSelectSection = { destination ->
            navigation.selectSection(destination)
            playback.closeBookPlayer()
            screen.changePlayerVisibility(false)
            screen.changeQueueVisibility(false)
            screen.changeTrackActions(null)
        }, musicContent = {
            MusicView(tracks, library.loaded, screen.selected, screen.playing, screen.ready,
                library.message ?: screen.message, library.chooseFolder, playback::select, playback::toggle,
                screen.entries, screen.showQueue, screen::changeQueueVisibility, screen::enqueue, screen::move,
                screen.mode, screen::changeMode, screen.shuffle, screen::toggleShuffle, screen.showPlayer,
                screen::changePlayerVisibility, progress, screen.trackActions, screen::changeTrackActions,
                screen.addedNotice != 0, screen::dismissNotice, playback::previous, { playback.advance() },
                sort, { choice -> preference.save(choice); sort = choice }, showMusicFooter = activeBook == null,
                stopAfterTrack = screen.stopAfterTrack, toggleStopAfterTrack = screen::toggleStopAfterTrack,
                seekMusic = playback::seekMusic)
        }, booksContent = {
            AudiobookLibraryScreen(books, catalog::progress, navigation.statusFilter, catalog.rootName,
                bookLibrary.scanning, activeBook != null, bookLibrary.message ?: playback.bookMessage,
                playingBookId = activeBook?.id?.takeIf { playback.bookPlaying },
                onSelectStatus = navigation::toggleFilter,
                onChooseRoot = bookLibrary.chooseRoot, onSelectBook = navigation::selectBook,
                onToggleBook = playback::toggleLibraryBook)
        }, miniPlayer = miniPlayer)
    }
}

@Composable
private fun FlowShell(section: FlowSection, onSelectSection: (FlowSection) -> Unit,
    readerContent: (@Composable () -> Unit)?, musicContent: @Composable () -> Unit,
    booksContent: @Composable () -> Unit, miniPlayer: (@Composable () -> Unit)?) {
    val colors = SuiteColors.current()
    Column(Modifier.fillMaxSize().background(colors.Background).windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("flow-shell")) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (readerContent != null) {
                readerContent()
            } else {
                if (section == FlowSection.MUSIC) musicContent() else booksContent()
                if (miniPlayer != null) {
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp)) { miniPlayer() }
                }
            }
        }
        FlowBottomNavigation(section, onSelectSection)
    }
}

@Composable
private fun BookReadingView(book: AudiobookBook, playback: MusicPlaybackService, onBack: () -> Unit) {
    val catalog = playback.audiobookCatalog
    var draft by remember(book.id) { mutableStateOf(catalog.progress(book.id)) }
    val active = playback.activeBook?.id == book.id
    val displayed = if (active) playback.currentBookProgress() else draft
    val position = rememberBookReadingPosition(book, playback, active, displayed)
    val progress = displayed ?: unreadBookProgress(book)
    fun saveTarget(target: BookPlaybackTarget) {
        val updated = BookProgress(progress.started, target.trackId, target.trackPositionMs)
        catalog.saveProgress(book.id, updated)
        draft = updated
    }
    fun seek(ms: Long) {
        if (playback.activeBook?.id == book.id) playback.seekBook(ms)
        else saveTarget(audiobookTarget(book.tracks, ms))
    }
    fun navigate(direction: Int) {
        if (active) playback.navigateBookChapter(direction)
        else progress.trackId?.let { saveTarget(navigateAudiobookChapter(book.tracks, it, direction)) }
    }
    AudiobookPlayerScreen(book, progress, position, active && playback.bookPlaying,
        playback.bookPlayerSpeed, playback.bookMessage.takeIf { active }, onBack,
        onToggle = { if (active) playback.toggleBook() else playback.playBook(book) }, onSeek = ::seek,
        onSkip = { seek(position + it) }, onSpeed = playback::setBookSpeed,
        onPrevious = { navigate(-1) }, onNext = { navigate(1) },
        musicReferenceHasArtist = playback.screen.selected?.let { it.artist != null } ?: true,
        onSelectChapter = { index ->
            val trackId = book.tracks[index].id
            if (active) playback.selectBookChapter(book, trackId) else saveTarget(BookPlaybackTarget(trackId, 0))
        })
}

@Composable
private fun rememberBookReadingPosition(book: AudiobookBook, playback: MusicPlaybackService, active: Boolean,
    displayed: BookProgress?): Long {
    // Use the reader's chapter list if a rescan made it differ from the live player's list.
    val sameTimeline = active && playback.activeBook?.tracks == book.tracks
    val sampling = sameTimeline && playback.bookPlaying
    val livePosition = rememberLiveBookPosition(book, playback, sampling)
    return if (sameTimeline) livePosition ?: playback.bookPlayerPositionMs
    else audiobookTotalPosition(book.tracks, displayed)
}

@Composable
private fun rememberLiveBookPosition(book: AudiobookBook, playback: MusicPlaybackService, sampling: Boolean): Long? {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var livePosition by remember(book, playback, sampling) { mutableStateOf<Long?>(null) }
    DisposableEffect(book, playback, lifecycle, sampling) {
        if (!sampling) return@DisposableEffect onDispose { }
        val handler = Handler(Looper.getMainLooper())
        val tick = object : Runnable {
            override fun run() {
                livePosition = playback.liveBookReadingPosition(book)
                handler.postDelayed(this, 100)
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> handler.post(tick)
                Lifecycle.Event.ON_STOP -> {
                    handler.removeCallbacks(tick)
                    livePosition = null
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            handler.removeCallbacks(tick)
        }
    }
    return livePosition
}

private fun unreadBookProgress(book: AudiobookBook) = BookProgress(false, book.tracks.firstOrNull()?.id, 0)

@Composable
internal fun MusicView(tracks: List<Track>, loaded: Boolean, selected: Track?, playing: Boolean, ready: Boolean,
    message: String?, chooseFolder: (() -> Unit)?, select: (Track) -> Unit, toggle: () -> Unit,
    entries: List<QueueEntry<Track>>, showQueue: Boolean, setShowQueue: (Boolean) -> Unit,
    enqueue: (Track) -> Unit, move: (Int, Int) -> Unit,
    mode: PlaybackMode, setMode: (PlaybackMode) -> Unit, shuffle: Boolean, toggleShuffle: () -> Unit,
    showPlayer: Boolean, setShowPlayer: (Boolean) -> Unit, progress: PlaybackProgress,
    trackActions: Track?, setTrackActions: (Track?) -> Unit, showAddedNotice: Boolean, dismissNotice: () -> Unit,
    previous: () -> Unit, next: () -> Unit, sort: LibrarySort, setSort: (LibrarySort) -> Unit,
    showMusicFooter: Boolean = true, stopAfterTrack: Boolean, toggleStopAfterTrack: () -> Unit,
    seekMusic: (Track, Long) -> Unit) {
    val colors = SuiteColors.current()
    Box(Modifier.fillMaxSize().background(colors.Background).systemBarsPadding()) {
        Box(if (showQueue || trackActions != null) Modifier.matchParentSize().clearAndSetSemantics {}
            else Modifier.matchParentSize()) {
            MusicLibraryScreen(tracks, loaded, selected, playing, ready, message, chooseFolder, select, toggle,
                showPlayer, progress, setTrackActions,
                showAddedNotice && !showQueue && trackActions == null,
                { dismissNotice(); setShowQueue(true) }, { setShowPlayer(true) }, sort, setSort, showMusicFooter)
            MusicPlayerOverlay(showPlayer, selected, playing, ready, progress, { setShowPlayer(false) },
                { setShowQueue(true) }, toggle, mode, setMode, shuffle, toggleShuffle, previous, next,
                stopAfterTrack, toggleStopAfterTrack, seekMusic)
        }
        MusicPanel(visible = showQueue, expandable = true, dismiss = { setShowQueue(false) }) {
                QueueView(entries, selected?.takeIf { ready }, if (showPlayer) "Retour au lecteur" else "Bibliothèque",
                    { setShowQueue(false) }, move, playing, toggle)
        }
        TrackActionsPanel(trackActions, { setTrackActions(null) }, enqueue, { setShowQueue(true) })
    }
}

@Composable
private fun rememberPlaybackProgress(playback: MusicPlaybackService, selected: Track?): PlaybackProgress {
    var progress by remember { mutableStateOf(PlaybackProgress(0, 0)) }
    LaunchedEffect(selected, playback) {
        if (selected == null) return@LaunchedEffect
        while (true) {
            progress = playback.currentMusicProgress()
            delay(250)
        }
    }
    return progress
}

@Composable
private fun BoxScope.MusicPlayerOverlay(visible: Boolean, track: Track?, playing: Boolean, ready: Boolean,
    progress: PlaybackProgress, back: () -> Unit, openQueue: () -> Unit, toggle: () -> Unit,
    mode: PlaybackMode, setMode: (PlaybackMode) -> Unit, shuffle: Boolean, toggleShuffle: () -> Unit,
    previous: () -> Unit, next: () -> Unit, stopAfterTrack: Boolean, toggleStopAfterTrack: () -> Unit,
    seekMusic: (Track, Long) -> Unit) {
    AnimatedVisibility(visible && track != null, enter = fadeIn(tween(300)), exit = fadeOut(tween(240))) {
        if (track != null) {
            NowPlayingView(track, playing, ready, progress, back, openQueue, toggle,
                mode, setMode, shuffle, toggleShuffle, previous, next, stopAfterTrack, toggleStopAfterTrack, seekMusic)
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
