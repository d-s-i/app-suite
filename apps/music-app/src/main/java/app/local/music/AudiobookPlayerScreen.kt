package app.local.music

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import app.suite.design.SuiteColors
import app.suite.design.SuiteIcon
import app.suite.design.SuiteIcons
import app.suite.design.SuiteChoicePopup
import app.suite.design.SuiteWheelPicker


@Composable
internal fun AudiobookPlayerScreen(book: AudiobookBook, progress: BookProgress, positionMs: Long, playing: Boolean,
    speed: Float, message: String?, onBack: () -> Unit, onToggle: () -> Unit, onSeek: (Long) -> Unit,
    onSkip: (Long) -> Unit, onSpeed: (Float) -> Unit, onPrevious: () -> Unit,
    onNext: () -> Unit, musicReferenceHasArtist: Boolean, onSelectChapter: (Int) -> Unit) = FlowControlFeedback {
    val trackIndex = book.tracks.indexOfFirst { it.id == progress.trackId }.coerceAtLeast(0)
    val currentTitle = chapterTitle(book.tracks, trackIndex)
    var chaptersOpen by remember(book.id) { mutableStateOf(false) }
    PlaybackScreenLayout("audiobook-player", "Livre audio", "Retour à la bibliothèque", onBack,
        backModifier = Modifier.testTag("back-to-audiobook-library"),
        art = { size -> AudiobookCover(book.coverUri, size) },
        details = {
            PlaybackTitle(book.title, book.author, "book-title")
            CurrentBookChapter(currentTitle, book.tracks.size > 1, onPrevious, onNext)
            AudiobookTimeline(book, positionMs, onSeek)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BookLabel(formatBookDuration(positionMs), Modifier.testTag("book-elapsed"), size = 14, secondary = true)
                BookLabel(formatBookDuration(book.durationMs), Modifier.testTag("book-total-duration"), size = 14, secondary = true)
            }
            message?.let { BookLabel(it, Modifier.padding(top = 6.dp), size = 14, secondary = true) }
        },
        pinTransport = true,
        musicReferenceDetails = {
            PlayerDetails(book.title, book.author.takeIf { musicReferenceHasArtist },
                PlaybackProgress(0, book.durationMs), SuiteColors.current())
        },
        transport = { primary, side ->
            BookTransport(primary, side, speed, playing, onToggle, onSkip, onSpeed,
                openChapters = { chaptersOpen = true })
        })
    if (chaptersOpen && book.tracks.isNotEmpty()) {
        SuiteChoicePopup(book.tracks.map { track ->
            "${track.chapterLabel} · ${formatBookDuration(track.durationMs)}"
        }, selectedIndex = trackIndex, title = "Chapitres", tag = "book-current-chapter",
            onDismiss = { chaptersOpen = false }, onConfirm = { index ->
                chaptersOpen = false
                onSelectChapter(index)
            })
    }
}

@Composable
private fun CurrentBookChapter(title: String, hasNavigation: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (hasNavigation) MusicIconButton(SuiteIcons.Chapter, "Chapitre précédent", onPrevious,
            Modifier.testTag("book-previous-chapter"), mirrored = true)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            BookLabel(if (hasNavigation) "Chapitres · $title" else title,
                Modifier.testTag("book-current-chapter").basicMarquee(iterations = Int.MAX_VALUE),
                size = 14, secondary = true, lines = 1)
        }
        if (hasNavigation) MusicIconButton(SuiteIcons.Chapter, "Chapitre suivant", onNext,
            Modifier.testTag("book-next-chapter"))
    }
}

private fun chapterTitle(tracks: List<BookTrackRecord>, index: Int): String =
    tracks.getOrNull(index)?.chapterLabel.orEmpty()

@Composable
private fun BookTransport(primary: Dp, side: Dp, speed: Float, playing: Boolean, onToggle: () -> Unit,
    onSkip: (Long) -> Unit, onSpeed: (Float) -> Unit, openChapters: () -> Unit) {
    PlaybackTransportRow(primary, "book-transport") {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            MusicIconButton(R.drawable.ic_music_queue, "Chapitres", openChapters,
                Modifier.testTag("book-current-chapter-adjuster").pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ -> change.consume() }
                })
            BookSkipButton("Reculer de 15 secondes", "book-back15", side, mirrored = true) { onSkip(-15_000) }
        }
        PrimaryPlaybackButton(playing, onToggle, primary, "Reprendre le livre", "Pause le livre",
            Modifier.testTag("book-play-pause"))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            BookSkipButton("Avancer de 15 secondes", "book-forward15", side) { onSkip(15_000) }
            SuiteWheelPicker(AUDIOBOOK_SPEEDS.map(::formatBookSpeed), AUDIOBOOK_SPEEDS.indexOf(speed).coerceAtLeast(0),
                onSelect = { onSpeed(AUDIOBOOK_SPEEDS[it]) }, tag = "book-speed",
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).flowHandPointer(),
                title = "Vitesse de lecture", showIndicator = false)
        }
    }
}

@Composable
private fun BookSkipButton(description: String, tag: String, width: Dp,
    mirrored: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.width(width).heightIn(min = 48.dp).testTag(tag).flowHandPointer()
        .semantics { contentDescription = description }.clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        SuiteIcon(SuiteIcons.Skip, mirrored = mirrored)
        BookLabel("15", size = 14, secondary = true)
    }
}

@Composable
private fun AudiobookTimeline(book: AudiobookBook, positionMs: Long, onSeek: (Long) -> Unit) {
    val colors = SuiteColors.current()
    val duration = book.durationMs.coerceAtLeast(0)
    val fraction = if (duration == 0L) 0f else (positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val seek by rememberUpdatedState(onSeek)
    val timeline = Modifier.fillMaxWidth().height(48.dp).testTag("book-timeline")
        .timelineGestures(book.id, duration) { positionMs -> seek(positionMs) }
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

internal fun formatBookSpeed(value: Float): String = if (value == value.toInt().toFloat()) "${value.toInt()}×" else "${value}×"
