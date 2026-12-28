package app.local.music

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.suite.design.SuiteColors
import app.suite.design.SuiteIcon
import app.suite.design.SuiteIcons
import app.suite.design.SuiteWheelPicker
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.headlineNorm


@Composable
internal fun AudiobookPlayerScreen(book: AudiobookBook, progress: BookProgress, positionMs: Long, playing: Boolean,
    speed: Float, message: String?, onBack: () -> Unit, onToggle: () -> Unit, onSeek: (Long) -> Unit,
    onSkip: (Long) -> Unit, onSpeed: (Float) -> Unit, onPrevious: () -> Unit,
    onNext: () -> Unit, onSelectChapter: (Int) -> Unit) = FlowControlFeedback {
    val trackIndex = book.tracks.indexOfFirst { it.id == progress.trackId }.coerceAtLeast(0)
    val currentTitle = chapterTitle(book.tracks, trackIndex)
    val colors = SuiteColors.current()
    Column(Modifier.fillMaxSize().background(colors.Background).padding(16.dp).testTag("audiobook-player")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MusicIconButton(SuiteIcons.Back, "Retour à la bibliothèque", onBack, Modifier.testTag("back-to-audiobook-library"))
            BasicText(book.title, Modifier.weight(1f), style = ProtonTheme.typography.headlineNorm,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val scroll = maxHeight < 400.dp || LocalDensity.current.fontScale > 1.3f
            Column(if (scroll) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxSize()) {
                BoxWithConstraints(Modifier.fillMaxWidth().then(if (scroll) Modifier.height(180.dp) else Modifier.weight(1f)),
                    contentAlignment = Alignment.Center) {
                    val coverSize = minOf(maxWidth * .72f, (maxHeight - 48.dp).coerceAtLeast(32.dp), 260.dp)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.border(1.dp, colors.Line, ProtonTheme.shapes.medium).padding(6.dp)) {
                            AudiobookCover(book.coverUri, coverSize)
                        }
                        BookLabel(book.author, Modifier.padding(top = 16.dp), size = 14, secondary = true, lines = 1)
                    }
                }
                if (book.tracks.size > 1) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        MusicIconButton(SuiteIcons.Chapter, "Chapitre précédent", onPrevious,
                            Modifier.testTag("book-previous-chapter"), mirrored = true)
                        SuiteWheelPicker(book.tracks.map { track ->
                            "${displayTrackTitle(track.title ?: track.name)} · ${formatBookDuration(track.durationMs)}"
                        }, selectedIndex = trackIndex, onSelect = onSelectChapter, tag = "book-current-chapter",
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).flowHandPointer()
                                .background(colors.Soft, ProtonTheme.shapes.medium),
                            displayValue = "Chapitres · $currentTitle", title = "Chapitres",
                            showIndicator = false, inlineAdjustmentEnabled = false)
                        MusicIconButton(SuiteIcons.Chapter, "Chapitre suivant", onNext,
                            Modifier.testTag("book-next-chapter"))
                    }
                } else {
                    BookLabel(currentTitle, Modifier.testTag("book-current-chapter"), size = 16, lines = 2)
                }
                Spacer(Modifier.height(16.dp))
                AudiobookTimeline(book, positionMs, onSeek)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    BookLabel(formatBookDuration(positionMs), Modifier.testTag("book-elapsed"), size = 14, secondary = true)
                    BookLabel(formatBookDuration(book.durationMs), Modifier.testTag("book-total-duration"), size = 14, secondary = true)
                }
                message?.let { BookLabel(it, Modifier.padding(top = 6.dp), size = 14, secondary = true) }
                Spacer(Modifier.height(16.dp))
                BookTransport(speed, playing, onToggle, onSkip, onSpeed)
            }
        }
    }
}

private fun chapterTitle(tracks: List<BookTrackRecord>, index: Int): String =
    tracks.getOrNull(index)?.let { displayTrackTitle(it.title ?: it.name) }.orEmpty()

@Composable
private fun BookTransport(speed: Float, playing: Boolean, onToggle: () -> Unit, onSkip: (Long) -> Unit,
    onSpeed: (Float) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("book-transport")) {
        val fontScale = LocalDensity.current.fontScale
        val playSize = if (maxWidth < 300.dp || fontScale > 1.3f) 56.dp else 68.dp
        val rowHeight = (12.dp + (22 * fontScale).dp) * 2
        Row(Modifier.fillMaxWidth().heightIn(min = rowHeight), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).padding(end = 4.dp), contentAlignment = Alignment.CenterEnd) {
                BookSkipButton("Reculer de 15 secondes", "book-back15", rowHeight, mirrored = true) { onSkip(-15_000) }
            }
            MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play,
                if (playing) "Pause le livre" else "Reprendre le livre", onToggle,
                Modifier.testTag("book-play-pause"), size = playSize, iconSize = 30.dp, emphasized = true)
            Row(Modifier.weight(1f).padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                BookSkipButton("Avancer de 15 secondes", "book-forward15", rowHeight) { onSkip(15_000) }
                SuiteWheelPicker(AUDIOBOOK_SPEEDS.map(::formatBookSpeed), AUDIOBOOK_SPEEDS.indexOf(speed).coerceAtLeast(0),
                    onSelect = { onSpeed(AUDIOBOOK_SPEEDS[it]) }, tag = "book-speed",
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).flowHandPointer(),
                    title = "Vitesse de lecture", showIndicator = false)
            }
        }
    }
}

@Composable
private fun BookSkipButton(description: String, tag: String, height: androidx.compose.ui.unit.Dp,
    mirrored: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.width(48.dp).height(height).testTag(tag).flowHandPointer()
        .semantics { contentDescription = description }.clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        SuiteIcon(SuiteIcons.Skip, mirrored = mirrored)
        BookLabel("15", Modifier.align(Alignment.BottomCenter), size = 14, secondary = true)
    }
}

@Composable
private fun AudiobookTimeline(book: AudiobookBook, positionMs: Long, onSeek: (Long) -> Unit) {
    val colors = SuiteColors.current()
    val duration = book.durationMs.coerceAtLeast(0)
    val fraction = if (duration == 0L) 0f else (positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val seek by rememberUpdatedState(onSeek)
    val timeline = Modifier.fillMaxWidth().height(48.dp).testTag("book-timeline")
        .timelineGestures(book.id, duration, seek)
        .semantics {
            contentDescription = "Progression du livre"
            progressBarRangeInfo = ProgressBarRangeInfo(positionMs.toFloat(), 0f..duration.toFloat())
            setProgress { requested ->
                if (duration > 0) seek(requested.toLong().coerceIn(0L, duration))
                true
            }
        }
    Canvas(timeline) {
        val radius = 6.dp.toPx()
        val start = radius
        val end = (size.width - radius).coerceAtLeast(start)
        val centerY = size.height / 2f
        val thumbX = start + (end - start) * fraction
        drawLine(colors.Line, Offset(start, centerY), Offset(end, centerY), 4.dp.toPx(), cap = StrokeCap.Round)
        if (fraction > 0f) drawLine(colors.Accent, Offset(start, centerY), Offset(thumbX, centerY), 4.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(colors.Accent, radius, Offset(thumbX, centerY))
    }
}

private fun Modifier.timelineGestures(bookId: String, duration: Long, onSeek: (Long) -> Unit): Modifier =
    pointerInput(bookId, duration) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val radius = 6.dp.toPx()
            do {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                val fraction = ((change.position.x - radius) / (size.width - 2 * radius)).coerceIn(0f, 1f)
                if (!change.pressed && duration > 0) onSeek((fraction * duration).toLong())
                change.consume()
            } while (change.pressed)
        }
    }

private fun formatBookSpeed(value: Float): String = if (value == value.toInt().toFloat()) "${value.toInt()}×" else "${value}×"
