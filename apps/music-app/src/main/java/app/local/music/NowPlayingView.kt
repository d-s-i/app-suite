package app.local.music

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.suite.design.*

internal class PlaybackProgress(position: Long, duration: Long) {
    private val length = duration.coerceAtLeast(0)
    private val elapsedMs = if (length == 0L) position.coerceAtLeast(0) else position.coerceIn(0, length)
    val fraction = if (length == 0L) 0f else elapsedMs.toFloat() / length
    val elapsed = clock(elapsedMs)
    val total = if (length == 0L) "–:––" else clock(length)

    private fun clock(millis: Long): String {
        val seconds = millis / 1000
        return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
    }
}

internal fun miniPlayerArtworkSize(availableWidth: Dp): Dp = (availableWidth * .16f).coerceIn(52.dp, 60.dp)

internal fun miniPlayerHeight(availableWidth: Dp): Dp = miniPlayerArtworkSize(availableWidth) + 20.dp

@Composable
internal fun MiniPlayer(track: Track, playing: Boolean, progress: PlaybackProgress, open: () -> Unit, toggle: () -> Unit) {
    val colors = SuiteColors.current()
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val artworkSize = miniPlayerArtworkSize(maxWidth)
        val rowHeight = miniPlayerHeight(maxWidth) - 10.dp
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(8.dp)).background(colors.Soft)
            .testTag("mini-player")) {
            Row(Modifier.fillMaxWidth().heightIn(min = rowHeight).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).heightIn(min = rowHeight)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .then(if (focused) Modifier.border(1.dp, colors.Accent, RoundedCornerShape(6.dp)) else Modifier)
                    .clickable(interactionSource = source, indication = null, onClick = open)
                    .semantics { contentDescription = "En cours de lecture" },
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(artworkSize).background(colors.Background).testTag("mini-art"), contentAlignment = Alignment.Center) {
                        RecordArt(Modifier.fillMaxSize(.74f))
                    }
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        BasicText(track.title, Modifier.testTag("mini-title"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            style = TextStyle(color = colors.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold))
                        track.artist?.let {
                            BasicText(it, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                style = TextStyle(color = colors.Muted, fontSize = 14.sp))
                        }
                    }
                }
                MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play,
                    if (playing) "Pause" else "Lecture", toggle, size = 56.dp, iconSize = 28.dp)
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(colors.Line).testTag("mini-progress")) {
                Box(Modifier.fillMaxWidth(progress.fraction).fillMaxHeight().background(colors.Ink))
            }
        }
    }
}

// The portrait reference uses about three quarters of the screen width for the artwork.
internal fun playerArtworkSize(width: Dp, height: Dp): Dp = minOf(width * .75f, height * .48f, 340.dp)

internal fun primaryPlaybackSize(width: Dp): Dp = (width / 360 * 72).coerceIn(64.dp, 84.dp)

internal fun playerGroupGap(height: Dp): Dp = (height * .035f).coerceIn(12.dp, 28.dp)

@Composable
internal fun NowPlayingView(track: Track, playing: Boolean, ready: Boolean, progress: PlaybackProgress,
    close: () -> Unit, openQueue: () -> Unit, toggle: () -> Unit,
    mode: PlaybackMode, setMode: (PlaybackMode) -> Unit, shuffle: Boolean, toggleShuffle: () -> Unit,
    previous: () -> Unit, next: () -> Unit) {
    val dismiss = rememberUpdatedState(close)
    val colors = SuiteColors.current()
    BoxWithConstraints(Modifier.fillMaxSize().testTag("now-playing")
        .background(Brush.verticalGradient(listOf(lerp(colors.Background, colors.Ink, .30f), colors.Background)))) {
        val art = playerArtworkSize(maxWidth, maxHeight)
        val primary = primaryPlaybackSize(maxWidth)
        val inset = (maxWidth / 15).coerceIn(16.dp, 28.dp)
        Column(Modifier.fillMaxSize().padding(horizontal = inset)) {
            PlayerHeader(close, Modifier.padding(top = 16.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val viewportHeight = maxHeight
                val gap = playerGroupGap(viewportHeight)
                val side = (maxWidth * .19f).coerceIn(48.dp, 62.dp)
                // The sections breathe on taller screens without pushing apart title and artist.
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight).padding(vertical = 12.dp)) {
                    Spacer(Modifier.weight(1f))
                    PlayerArtwork(art, Modifier.align(Alignment.CenterHorizontally), dismiss.value)
                    Spacer(Modifier.height(gap + 12.dp))
                    PlayerDetails(track, progress, colors)
                    Spacer(Modifier.height(gap))
                    PlayerTransport(previous, next, ready, playing, toggle, primary, side,
                        mode, setMode, shuffle, toggleShuffle, Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(gap))
                    PlayerQueueControl(openQueue)
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PlayerHeader(close: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SuiteColors.current()
    Row(modifier.fillMaxWidth().testTag("player-heading"), verticalAlignment = Alignment.CenterVertically) {
        MusicIconButton(SuiteIcons.Back, "Bibliothèque", close, iconModifier = Modifier.rotate(-90f))
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            BasicText("Liste de lecture", style = TextStyle(color = colors.Ink, fontSize = 22.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
        }
        Spacer(Modifier.width(48.dp))
    }
}

@Composable
private fun PlayerArtwork(size: Dp, modifier: Modifier = Modifier, dismiss: () -> Unit) {
    Box(modifier.size(size).clip(RoundedCornerShape(6.dp))
        .background(lerp(SuiteColors.current().Background, SuiteColors.current().Ink, .18f)).testTag("track-art")
        .pointerInput(Unit) {
            var drag = 0f
            detectVerticalDragGestures(onDragStart = { drag = 0f }, onDragEnd = {
                if (drag > 64.dp.toPx()) dismiss()
            }) { change, amount -> change.consume(); drag += amount }
        }, contentAlignment = Alignment.Center) {
        RecordArt(Modifier.fillMaxSize(.75f))
    }
}

@Composable
private fun PlayerDetails(track: Track, progress: PlaybackProgress, colors: SuitePalette) {
    Column(Modifier.fillMaxWidth()) {
        BasicText(track.title, Modifier.align(Alignment.CenterHorizontally).testTag("playing-title")
            .basicMarquee(iterations = Int.MAX_VALUE), maxLines = 1, softWrap = false,
            style = TextStyle(color = colors.Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold))
        track.artist?.let { artist ->
            BasicText(artist, Modifier.align(Alignment.CenterHorizontally), maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = TextStyle(color = colors.Muted, fontSize = 14.sp))
        }
        Column(Modifier.fillMaxWidth().padding(top = 20.dp).testTag("track-progress")) {
            Canvas(Modifier.fillMaxWidth().height(10.dp).semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(progress.fraction, 0f..1f)
            }) {
                val inset = 4.dp.toPx()
                val left = Offset(inset, center.y)
                val right = Offset((size.width - inset).coerceAtLeast(inset), center.y)
                val head = Offset(left.x + (right.x - left.x) * progress.fraction, center.y)
                drawLine(colors.Muted.copy(alpha = .55f), left, right, 3.dp.toPx(), StrokeCap.Round)
                if (progress.fraction > 0) drawLine(colors.Ink, left, head, 3.dp.toPx(), StrokeCap.Round)
                drawCircle(colors.Ink, radius = inset, center = head)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BasicText(progress.elapsed, style = TextStyle(color = colors.Muted))
                BasicText(progress.total, style = TextStyle(color = colors.Muted))
            }
        }
    }
}

@Composable
private fun PlayerTransport(previous: () -> Unit, next: () -> Unit, ready: Boolean, playing: Boolean,
    toggle: () -> Unit, primary: Dp, side: Dp, mode: PlaybackMode, setMode: (PlaybackMode) -> Unit,
    shuffle: Boolean, toggleShuffle: () -> Unit, modifier: Modifier) {
    Row(modifier.widthIn(max = 440.dp).fillMaxWidth().height(primary).testTag("transport"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        RepeatButton(mode, setMode)
        MusicIconButton(R.drawable.ic_music_next_track, "Titre précédent", previous, mirrored = true,
            size = side, iconSize = 34.dp)
        if (ready) MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play,
            if (playing) "Pause" else "Lecture", toggle, size = primary, emphasized = true,
            iconSize = primary * .50f)
        else Spacer(Modifier.size(primary))
        MusicIconButton(R.drawable.ic_music_next_track, "Titre suivant", next, size = side, iconSize = 34.dp)
        ShuffleButton(shuffle, toggleShuffle)
    }
}

@Composable
private fun PlayerQueueControl(openQueue: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(48.dp).testTag("full-player-queue-row")) {
        Box(Modifier.align(Alignment.CenterEnd).testTag("full-player-queue")) {
            MusicIconButton(R.drawable.ic_music_queue, "Ouvrir la file d’attente", openQueue)
        }
    }
}

@Composable
private fun RecordArt(modifier: Modifier) {
    val colors = SuiteColors.current()
    Canvas(modifier) {
        val width = size.minDimension
        val disc = lerp(colors.Background, colors.Ink, .29f)
        val rings = lerp(colors.Background, colors.Ink, .18f)
        drawCircle(disc)
        drawCircle(rings, radius = width * .167f)
        drawCircle(disc, radius = width * .134f)
        drawCircle(rings, radius = width * .042f)
    }
}
