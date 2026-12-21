package app.local.audiobook

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.suite.design.*
import me.proton.core.compose.theme.ProtonTheme

/** Audible-inspired placement only: no third-party artwork, components or assets. */
@Composable
internal fun PlayerScreen(book: AudioBook, speed: Float, onSpeed: (Float) -> Unit,
    onSeek: (Long) -> Unit, onSkip: (Long) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val progress = playerProgress(book, PlaybackService.activeBook.value,
        PlaybackService.playing.value, PlaybackService.elapsed.value)
    var previewPosition by remember(book.id) { mutableStateOf<Long?>(null) }
    val position = progress.displayedPosition(previewPosition)
    var showChapters by remember(book.id) { mutableStateOf(false) }
    val chapters = playerChapters(book, PlaybackService.chapter.value.takeIf { progress.active }, position,
        PlaybackService.embeddedChapters.value)

    Column(modifier.fillMaxSize().testTag("player-screen")) {
        PlayerCover(book, Modifier.weight(1f))
        PlayerChapterHeader(book.missing, chapters, { showChapters = !showChapters }) {
            PlaybackService.send(context, it)
        }
        PlayerTimeline(book, position, onSeek) { previewPosition = it }
        Spacer(Modifier.height(16.dp))
        if (!book.missing) {
            TransportRow(speed, progress.playing,
                onSpeed = { onSpeed(it); showChapters = false }, onSkip = onSkip,
                onPlay = { PlaybackService.send(context, playCommand(progress.active, progress.playing), book.id) })
            VisibleChapterList(showChapters, chapters) { index ->
                PlaybackService.chapter.value = index
                PlaybackService.send(context, "chapter")
                showChapters = false
            }
        }
    }
}

@Composable
private fun PlayerCover(book: AudioBook, modifier: Modifier) {
    val colors = SuiteColors.current()
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val size = minOf(maxWidth * 0.72f, maxHeight * 0.85f, 260.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.border(1.dp, colors.Line, ProtonTheme.shapes.medium).padding(6.dp)) {
                Cover(book.coverUri, size)
            }
            Spacer(Modifier.height(16.dp))
            Label(book.author, size = 14, secondary = true)
        }
    }
}

@Composable
private fun PlayerChapterHeader(missing: Boolean, chapters: PlayerChapters, onToggle: () -> Unit, onNavigate: (String) -> Unit) {
    if (missing) {
        Label("Fichier introuvable", Modifier.padding(vertical = 12.dp), size = 14)
    } else if (chapters.hasNavigation) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SuiteIconButton(SuiteIcons.Chapter, "Chapitre précédent",
                { onNavigate("previous") }, Modifier.testTag("previous-chapter"), mirrored = true)
            val name = chapters.names[chapters.current.coerceIn(chapters.names.indices)]
            SuiteTextAction("Chapitres · $name", onToggle,
                Modifier.weight(1f).background(SuiteColors.current().Soft, ProtonTheme.shapes.medium).testTag("open-chapters"))
            SuiteIconButton(SuiteIcons.Chapter, "Chapitre suivant",
                { onNavigate("next") }, Modifier.testTag("next-chapter"))
        }
    }
}

@Composable
private fun VisibleChapterList(expanded: Boolean, chapters: PlayerChapters, onSelect: (Int) -> Unit) {
    if (!chapters.visibleWhen(expanded)) return
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 180.dp)
        .background(SuiteColors.current().Soft, ProtonTheme.shapes.medium).testTag("chapter-list")) {
        itemsIndexed(chapters.names) { index, title ->
            SuiteTextAction(title, { onSelect(index) }, Modifier.fillMaxWidth().testTag("chapter-$index"),
                emphasized = index == chapters.current)
        }
    }
}

private val SPEED_LABELS = SPEEDS.map(::formatSpeed)

internal fun transportPlaySize(width: Dp, fontScale: Float): Dp =
    if (width < 300.dp || fontScale > 1.3f) 56.dp else 68.dp

@Composable
private fun TransportRow(speed: Float, playing: Boolean, onSpeed: (Float) -> Unit,
    onSkip: (Long) -> Unit, onPlay: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        val playSize = transportPlaySize(maxWidth, fontScale)
        val rowHeight = (12.dp + (22 * fontScale).dp) * 2
        Row(Modifier.fillMaxWidth().heightIn(min = rowHeight), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).padding(end = 4.dp), contentAlignment = Alignment.CenterEnd) {
                SkipButton("Reculer de 15 secondes", "backward", rowHeight, mirrored = true) { onSkip(-15_000L) }
            }
            PlayPauseButton(playing, playSize, onPlay)
            Row(Modifier.weight(1f).padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                SkipButton("Avancer de 15 secondes", "forward", rowHeight) { onSkip(15_000L) }
                SuiteWheelPicker(SPEED_LABELS, SPEEDS.indexOf(speed).coerceAtLeast(0),
                    onSelect = { index -> onSpeed(SPEEDS[index]) },
                    tag = "speed-label", modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                    title = "Vitesse de lecture", showIndicator = false)
            }
        }
    }
}

@Composable
private fun PlayPauseButton(playing: Boolean, size: Dp, onClick: () -> Unit) {
    val (icon, description) = if (playing) SuiteIcons.Pause to "Pause" else SuiteIcons.Play to "Lire"
    SuiteIconButton(icon, description, onClick,
        Modifier.testTag("play-pause"), size = size, iconSize = 30.dp, emphasized = true)
}

@Composable
private fun SkipButton(description: String, tag: String, height: Dp,
    mirrored: Boolean = false, onClick: () -> Unit) {
    // Center the glyph on the transport axis, not the combined glyph-and-caption stack.
    Box(Modifier.width(48.dp).height(height).semantics { contentDescription = description }
        .clickable(role = Role.Button, onClick = onClick).testTag(tag), contentAlignment = Alignment.Center) {
        SuiteIcon(SuiteIcons.Skip, Modifier.testTag("$tag-icon"), mirrored = mirrored)
        Label("15", Modifier.align(Alignment.BottomCenter), size = 14, secondary = true)
    }
}
