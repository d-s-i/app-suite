package app.local.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.suite.design.SuiteColors
import app.suite.design.SuiteTextAction

@Composable
internal fun MusicLibraryScreen(tracks: List<Track>, loaded: Boolean, selected: Track?, playing: Boolean, ready: Boolean,
    message: String?, chooseFolder: (() -> Unit)?, select: (Track) -> Unit, toggle: () -> Unit,
    hiddenFromAccessibility: Boolean, progress: PlaybackProgress,
    openTrackActions: (Track) -> Unit, showAddedNotice: Boolean, openQueue: () -> Unit, openPlayer: () -> Unit,
    sort: LibrarySort, setSort: (LibrarySort) -> Unit, showMusicFooter: Boolean = true) {
    val colors = SuiteColors.current()
    BoxWithConstraints(Modifier.fillMaxSize().then(if (hiddenFromAccessibility) Modifier.clearAndSetSemantics {} else Modifier)
        .background(Brush.verticalGradient(0f to lerp(colors.Background, colors.Accent, .26f),
            .34f to colors.Background, 1f to colors.Background))
        .padding(vertical = 8.dp)) {
        val compact = maxHeight < 400.dp
        Column(Modifier.fillMaxSize()) {
            val libraryInset = Modifier.padding(horizontal = 16.dp)
            Column(libraryInset) {
                LibraryHeader(tracks, openQueue, compact, sort, setSort)
                LibraryStatus(chooseFolder, message, loaded && tracks.isEmpty())
            }
            LazyColumn(Modifier.weight(1f).then(libraryInset).testTag("music-library-list"),
                contentPadding = PaddingValues(bottom = if (showMusicFooter) 0.dp else 84.dp)) {
                items(tracks, key = { it.uri.toString() }) { track ->
                    LibraryTrackRow(track, track.uri == selected?.uri, playing, compact, { select(track) }, { openTrackActions(track) })
                }
            }
            if (showMusicFooter) LibraryPlaybackFooter(showAddedNotice, openQueue, selected?.takeIf { ready }, playing, progress, openPlayer, toggle)
        }
    }
}

@Composable
private fun LibraryStatus(chooseFolder: (() -> Unit)?, message: String?, empty: Boolean) {
    val colors = SuiteColors.current()
    if (chooseFolder != null) SuiteTextAction("Choisir Music/", onClick = chooseFolder)
    if (message != null) BasicText(message, style = TextStyle(color = colors.Error))
    if (empty) BasicText("Aucun morceau", style = TextStyle(color = colors.Ink))
}

@Composable
private fun LibraryPlaybackFooter(showAddedNotice: Boolean, openQueue: () -> Unit, track: Track?, playing: Boolean,
    progress: PlaybackProgress, openPlayer: () -> Unit, toggle: () -> Unit) {
    if (showAddedNotice) AddedToQueueNotice(openQueue)
    if (track != null) {
        if (showAddedNotice) Spacer(Modifier.height(4.dp))
        Box(Modifier.padding(horizontal = 8.dp)) {
            MiniPlayer(track, playing, progress, openPlayer, toggle)
        }
    }
}
