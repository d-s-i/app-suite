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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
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
import androidx.compose.ui.semantics.selected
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
internal fun MiniPlayer(track: Track, playing: Boolean, progress: PlaybackProgress, open: () -> Unit, toggle: () -> Unit) =
    MiniPlayer(track.title, track.artist, playing, progress, open, toggle) { RecordArt(Modifier.fillMaxSize(.74f)) }

@Composable
internal fun MiniPlayer(title: String, subtitle: String?, playing: Boolean, progress: PlaybackProgress,
    open: () -> Unit, toggle: () -> Unit, tag: String = "mini-player", titleTag: String = "mini-title",
    toggleTag: String = "mini-toggle", playLabel: String = "Lecture", pauseLabel: String = "Pause",
    artwork: @Composable (Dp) -> Unit) {
    val colors = SuiteColors.current()
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val artworkSize = miniPlayerArtworkSize(maxWidth)
        val rowHeight = miniPlayerHeight(maxWidth) - 10.dp
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(8.dp)).background(colors.Soft)
            .testTag(tag)) {
            Row(Modifier.fillMaxWidth().heightIn(min = rowHeight).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).heightIn(min = rowHeight)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .then(if (focused) Modifier.border(1.dp, colors.Accent, RoundedCornerShape(6.dp)) else Modifier)
                    .clickable(interactionSource = source, indication = null, onClick = open)
                    .semantics { contentDescription = "En cours de lecture" },
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(artworkSize).background(colors.Background).testTag("mini-art"), contentAlignment = Alignment.Center) {
                        artwork(artworkSize)
                    }
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        BasicText(title, Modifier.testTag(titleTag), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            style = TextStyle(color = colors.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold))
                        subtitle?.let {
                            BasicText(it, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                style = TextStyle(color = colors.Muted, fontSize = 14.sp))
                        }
                    }
                }
                MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play,
                    if (playing) pauseLabel else playLabel, toggle, Modifier.testTag(toggleTag), size = 56.dp, iconSize = 28.dp)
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
    previous: () -> Unit, next: () -> Unit, stopAfterTrack: Boolean, toggleStopAfterTrack: () -> Unit) {
    val dismiss = rememberUpdatedState(close)
    PlaybackScreenLayout("now-playing", "Liste de lecture", "Bibliothèque", close,
        art = { size -> RecordPlayerArtwork(size, dismiss.value) },
        details = { PlayerDetails(track.title, track.artist, progress, SuiteColors.current()) },
        transport = { primary, side ->
            PlayerTransport(previous, next, ready, playing, toggle, primary, side, mode, setMode, shuffle, toggleShuffle)
        }, footer = { PlayerFooter(openQueue, stopAfterTrack, toggleStopAfterTrack) })
}

@Composable
internal fun PlaybackScreenLayout(tag: String, heading: String, backLabel: String, close: () -> Unit,
    backModifier: Modifier = Modifier, art: @Composable (Dp) -> Unit, details: @Composable () -> Unit,
    transport: @Composable (Dp, Dp) -> Unit, pinTransport: Boolean = false, footer: (@Composable () -> Unit)? = null,
    musicReferenceDetails: (@Composable () -> Unit)? = null) {
    val colors = SuiteColors.current()
    BoxWithConstraints(Modifier.fillMaxSize().testTag(tag)
        .background(Brush.verticalGradient(listOf(lerp(colors.Background, colors.Ink, .30f), colors.Background)))) {
        val artSize = playerArtworkSize(maxWidth, maxHeight)
        val primary = primaryPlaybackSize(maxWidth)
        val inset = (maxWidth / 15).coerceIn(16.dp, 28.dp)
        val side = ((maxWidth - inset * 2) * .19f).coerceIn(48.dp, 62.dp)
        val alignBookToMusic = musicReferenceDetails != null && maxHeight >= 720.dp
        val controls: @Composable () -> Unit = { transport(primary, side) }
        val artwork: @Composable () -> Unit = { art(artSize) }
        Column(Modifier.fillMaxSize().padding(horizontal = inset)) {
            PlayerHeader(close, heading, backLabel, backModifier, Modifier.padding(top = 16.dp))
            val body = Modifier.weight(1f).fillMaxWidth()
            if (alignBookToMusic && musicReferenceDetails != null) {
                MusicAlignedBookBody(body, artSize, musicReferenceDetails, artwork, details, controls)
            } else {
                ScrollablePlayerDetails(body, artwork, details) { gap ->
                    if (!pinTransport) ScrollingPlayerControls(gap, controls, footer)
                }
                if (pinTransport) {
                    Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp)) { controls() }
                }
            }
        }
    }
}

@Composable
private fun ScrollablePlayerDetails(modifier: Modifier, art: @Composable () -> Unit,
    details: @Composable () -> Unit, controls: @Composable ColumnScope.(Dp) -> Unit = {}) {
    BoxWithConstraints(modifier) {
        val gap = playerGroupGap(maxHeight)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
            .padding(vertical = 12.dp)) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.align(Alignment.CenterHorizontally)) { art() }
            Spacer(Modifier.height(gap + 12.dp))
            details()
            controls(gap)
            Spacer(Modifier.weight(1f))
        }
    }
}

// Use the original scrolling music layout as the reference; extra book details scroll independently.
@Composable
private fun MusicAlignedBookBody(modifier: Modifier, artSize: Dp, referenceDetails: @Composable () -> Unit,
    art: @Composable () -> Unit, details: @Composable () -> Unit, transport: @Composable () -> Unit) {
    Layout(modifier = modifier, content = {
        Box { referenceDetails() }
        Box { ScrollablePlayerDetails(Modifier.fillMaxSize(), art, details) }
        Box(contentAlignment = Alignment.Center) { transport() }
    }) { children, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val loose = constraints.copy(minHeight = 0, minWidth = 0)
        val reference = children[0].measure(loose)
        val controls = children[2].measure(loose)
        val gap = playerGroupGap(height.toDp())
        val before = 12.dp.roundToPx() + artSize.roundToPx() + (gap + 12.dp).roundToPx() +
            reference.height + gap.roundToPx()
        val after = gap.roundToPx() + 48.dp.roundToPx() + 12.dp.roundToPx()
        val top = musicReferenceTransportTop(height, before, controls.height, after)
        val body = children[1].measure(Constraints.fixed(width, top))
        layout(width, height) {
            body.placeRelative(0, 0)
            controls.placeRelative((width - controls.width) / 2, top)
        }
    }
}

internal fun musicReferenceTransportTop(height: Int, before: Int, controls: Int, after: Int): Int {
    val spare = (height - before - controls - after).coerceAtLeast(0)
    return (before + (spare + 1) / 2).coerceAtMost((height - controls - 8).coerceAtLeast(0))
}

@Composable
private fun ColumnScope.ScrollingPlayerControls(gap: Dp, transport: @Composable () -> Unit,
    footer: (@Composable () -> Unit)?) {
    Spacer(Modifier.height(gap))
    Box(Modifier.align(Alignment.CenterHorizontally)) { transport() }
    if (footer != null) {
        Spacer(Modifier.height(gap))
        footer()
    }
}

@Composable
private fun PlayerHeader(close: () -> Unit, heading: String, backLabel: String, backModifier: Modifier, modifier: Modifier) {
    val colors = SuiteColors.current()
    Row(modifier.fillMaxWidth().testTag("player-heading"), verticalAlignment = Alignment.CenterVertically) {
        MusicIconButton(SuiteIcons.Back, backLabel, close, backModifier)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            BasicText(heading, style = TextStyle(color = colors.Ink, fontSize = 22.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
        }
        Spacer(Modifier.width(48.dp))
    }
}

@Composable
private fun RecordPlayerArtwork(size: Dp, dismiss: () -> Unit) {
    Box(Modifier.size(size).clip(RoundedCornerShape(6.dp))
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
internal fun PlayerDetails(title: String, artist: String?, progress: PlaybackProgress, colors: SuitePalette) {
    Column(Modifier.fillMaxWidth()) {
        PlaybackTitle(title, artist, "playing-title")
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
internal fun PlaybackTitle(title: String, subtitle: String?, tag: String) {
    val colors = SuiteColors.current()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText(title, Modifier.testTag(tag).basicMarquee(iterations = Int.MAX_VALUE), maxLines = 1, softWrap = false,
            style = TextStyle(color = colors.Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold))
        subtitle?.let {
            BasicText(it, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = TextStyle(color = colors.Muted, fontSize = 14.sp))
        }
    }
}

@Composable
internal fun PlaybackTransportRow(primary: Dp, tag: String, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.widthIn(max = 440.dp).fillMaxWidth().height(primary).testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        content = content)
}

@Composable
internal fun PrimaryPlaybackButton(playing: Boolean, toggle: () -> Unit, size: Dp, playLabel: String = "Lecture",
    pauseLabel: String = "Pause", modifier: Modifier = Modifier) {
    MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play, if (playing) pauseLabel else playLabel,
        toggle, modifier, size = size, emphasized = true, iconSize = size * .50f)
}

@Composable
private fun PlayerTransport(previous: () -> Unit, next: () -> Unit, ready: Boolean, playing: Boolean,
    toggle: () -> Unit, primary: Dp, side: Dp, mode: PlaybackMode, setMode: (PlaybackMode) -> Unit,
    shuffle: Boolean, toggleShuffle: () -> Unit) {
    PlaybackTransportRow(primary, "transport") {
        RepeatButton(mode, setMode)
        MusicIconButton(R.drawable.ic_music_next_track, "Titre précédent", previous, mirrored = true,
            size = side, iconSize = 34.dp)
        if (ready) PrimaryPlaybackButton(playing, toggle, primary)
        else Spacer(Modifier.size(primary))
        MusicIconButton(R.drawable.ic_music_next_track, "Titre suivant", next, size = side, iconSize = 34.dp)
        ShuffleButton(shuffle, toggleShuffle)
    }
}

@Composable
private fun PlayerFooter(openQueue: () -> Unit, stopAfterTrack: Boolean, toggleStopAfterTrack: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(48.dp).testTag("full-player-queue-row")) {
        MusicIconButton(R.drawable.ic_music_stop_after_track, "Arrêter après ce morceau", toggleStopAfterTrack,
            Modifier.align(Alignment.CenterStart).testTag("stop-after-track").semantics { selected = stopAfterTrack },
            accentIcon = stopAfterTrack)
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
