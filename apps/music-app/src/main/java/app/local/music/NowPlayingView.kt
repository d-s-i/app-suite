package app.local.music

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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

internal fun miniPlayerArtworkSize(availableWidth: Dp): Dp = (availableWidth * .13f).coerceIn(44.dp, 52.dp)

internal fun miniPlayerHeight(availableWidth: Dp): Dp = miniPlayerArtworkSize(availableWidth) + 20.dp

@Composable
internal fun MiniPlayer(track: Track, playing: Boolean, progress: PlaybackProgress, open: () -> Unit, toggle: () -> Unit) {
    val colors = SuiteColors.current()
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val artworkSize = miniPlayerArtworkSize(maxWidth)
        val rowHeight = artworkSize + 10.dp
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
                            style = TextStyle(color = colors.Ink, fontWeight = FontWeight.Bold))
                        track.artist?.let {
                            BasicText(it, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                style = TextStyle(color = colors.Muted, fontSize = 12.sp))
                        }
                    }
                }
                MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play,
                    if (playing) "Pause" else "Lecture", toggle)
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(colors.Line).testTag("mini-progress")) {
                Box(Modifier.fillMaxWidth(progress.fraction).fillMaxHeight().background(colors.Ink))
            }
        }
    }
}

// The portrait reference uses about three quarters of the screen width for the artwork.
internal fun playerArtworkSize(width: Dp, height: Dp): Dp = minOf(width * .75f, height * .48f, 340.dp)

// Use less spacing when the artwork already takes up more of the vertical budget.
internal fun playerSectionGap(artwork: Dp, height: Dp): Dp =
    (height * .043f + 2.dp - (artwork - height * .35f).coerceAtLeast(0.dp) * .22f).coerceIn(12.dp, 28.dp)

internal fun primaryPlaybackSize(width: Dp): Dp = (width / 360 * 64).coerceIn(56.dp, 76.dp)

internal fun playerArtworkTopOffset(height: Dp): Dp = maxOf(48.dp, height * .075f)

internal fun playerDetailsTopOffset(height: Dp, artwork: Dp): Dp =
    maxOf(playerArtworkTopOffset(height) + artwork + 16.dp, height * .50f)

internal fun playerDetailsHeight(hasArtist: Boolean, spacing: Dp): Dp =
    if (hasArtist) 23.dp + 17.dp + spacing + 27.dp else 23.dp + spacing * 2 + 27.dp

// Centers measured in the portrait reference, excluding the system navigation bar.
internal fun playerTransportTopOffset(height: Dp, detailsBottom: Dp, transportHeight: Dp): Dp =
    maxOf(height * .784f - transportHeight / 2, detailsBottom + 12.dp)

internal fun playerModeControlsTopOffset(height: Dp, transportTop: Dp, transportHeight: Dp): Dp =
    maxOf(height * .896f - 24.dp, transportTop + transportHeight + 12.dp)

internal fun playerControlInset(width: Dp): Dp = (width * .094f - 24.dp).coerceAtLeast(0.dp)

internal fun playerUsesAnchors(height: Dp, fontScale: Float, modeControlsTop: Dp): Boolean =
    height >= 520.dp && fontScale < 1.3f && modeControlsTop + 48.dp <= height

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
        val gap = playerSectionGap(art, maxHeight)
        val inset = (maxWidth / 15).coerceIn(16.dp, 28.dp)
        val artTop = playerArtworkTopOffset(maxHeight)
        val detailsTop = playerDetailsTopOffset(maxHeight, art)
        val detailsBottom = detailsTop + playerDetailsHeight(track.artist != null, gap)
        val transportHeight = primary + 8.dp
        val transportTop = playerTransportTopOffset(maxHeight, detailsBottom, transportHeight)
        val modeControlsTop = playerModeControlsTopOffset(maxHeight, transportTop, transportHeight)
        val controlsInset = playerControlInset(maxWidth)
        if (!playerUsesAnchors(maxHeight, LocalDensity.current.fontScale, modeControlsTop)) {
            Column(Modifier.fillMaxSize().padding(horizontal = inset)) {
                PlayerHeader(close, Modifier.padding(top = 8.dp))
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(bottom = 8.dp)) {
                    Spacer(Modifier.height(12.dp))
                    PlayerArtwork(art, Modifier.align(Alignment.CenterHorizontally), dismiss.value)
                    Spacer(Modifier.height(16.dp))
                    PlayerDetails(track, progress, colors, gap)
                    Spacer(Modifier.height(20.dp))
                    PlayerTransport(previous, next, ready, playing, toggle, primary)
                    Spacer(Modifier.height(12.dp))
                    PlayerSecondaryControls(mode, setMode, shuffle, toggleShuffle, openQueue)
                }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                PlayerHeader(close, Modifier.align(Alignment.TopCenter).padding(horizontal = inset))
                PlayerArtwork(art, Modifier.align(Alignment.TopCenter).offset(y = artTop), dismiss.value)
                PlayerDetails(track, progress, colors, gap,
                    Modifier.align(Alignment.TopCenter).offset(y = detailsTop).padding(horizontal = inset))
                PlayerTransport(previous, next, ready, playing, toggle, primary,
                    Modifier.align(Alignment.TopCenter).offset(y = transportTop).padding(horizontal = controlsInset))
                PlayerSecondaryControls(mode, setMode, shuffle, toggleShuffle, openQueue,
                    Modifier.align(Alignment.TopCenter).offset(y = modeControlsTop).padding(horizontal = controlsInset))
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
            BasicText("Liste de lecture", style = TextStyle(color = colors.Ink, fontSize = 16.sp,
                fontWeight = FontWeight.Bold))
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
private fun PlayerDetails(track: Track, progress: PlaybackProgress, colors: SuitePalette, spacing: Dp,
    modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        BasicText(track.title, Modifier.align(Alignment.CenterHorizontally).testTag("playing-title"), maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            style = TextStyle(color = colors.Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold))
        track.artist?.let { artist ->
            BasicText(artist, Modifier.align(Alignment.CenterHorizontally), maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = TextStyle(color = colors.Muted, fontSize = 14.sp))
        }
        val progressGap = if (track.artist == null) spacing * 2 else spacing
        Column(Modifier.fillMaxWidth().padding(top = progressGap).testTag("track-progress")) {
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
    toggle: () -> Unit, primary: Dp, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(primary + 8.dp).testTag("transport"),
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically) {
        MusicIconButton(R.drawable.ic_music_next_track, "Titre précédent", previous, mirrored = true,
            size = 56.dp, iconSize = 30.dp)
        if (ready) MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play,
            if (playing) "Pause" else "Lecture", toggle, size = primary, emphasized = true,
            iconSize = primary * .50f)
        else Spacer(Modifier.size(primary))
        MusicIconButton(R.drawable.ic_music_next_track, "Titre suivant", next, size = 56.dp, iconSize = 30.dp)
    }
}

@Composable
private fun PlayerSecondaryControls(mode: PlaybackMode, setMode: (PlaybackMode) -> Unit, shuffle: Boolean,
    toggleShuffle: () -> Unit, openQueue: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(48.dp).testTag("player-secondary-controls")) {
        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            ShuffleButton(shuffle, toggleShuffle)
            RepeatButton(mode, setMode)
        }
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
