package app.local.music

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.suite.design.*
import me.proton.core.presentation.R as CoreIcons

@Composable
internal fun LibraryTrackRow(track: Track, current: Boolean, playing: Boolean, compact: Boolean, select: () -> Unit,
    openActions: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).pointerHoverIcon(PointerIcon.Hand)
            .then(if (focused) Modifier.border(1.dp, colors.Accent, RoundedCornerShape(4.dp)) else Modifier)
            .clickable(interactionSource = source, indication = null, onClick = select)
            .padding(vertical = if (compact) 6.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            TrackTile(size = 48.dp, cornerRadius = 4.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (current) {
                        LibraryPlaybackIndicator(playing)
                        Spacer(Modifier.width(4.dp))
                    }
                    BasicText(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(color = if (current) colors.Accent else colors.Ink, fontSize = 16.sp))
                }
                track.artist?.let { BasicText(it, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(color = colors.Muted, fontSize = 13.sp)) }
            }
        }
        MusicIconButton(CoreIcons.drawable.ic_proton_three_dots_vertical, "Options pour ${track.title}", openActions,
            iconModifier = Modifier.alpha(.65f))
    }
}

private val queueRowHeight = 64.dp

@Composable
internal fun ColumnScope.QueueView(entries: List<QueueEntry<Track>>, current: Track?, backLabel: String,
    back: () -> Unit, move: (Int, Int) -> Unit, playing: Boolean, toggle: () -> Unit) {
    val colors = SuiteColors.current()
    Row(verticalAlignment = Alignment.CenterVertically) {
        MusicIconButton(SuiteIcons.Back, backLabel, back)
        BasicText("File d’attente", style = TextStyle(color = colors.Ink, fontSize = 20.sp,
            fontWeight = FontWeight.Bold))
    }
    if (current != null) QueueCurrentTrack(current, playing, toggle)
    BasicText("À venir", style = TextStyle(color = colors.Muted))
    UpcomingTracks(entries, move)
}

@Composable
private fun QueueCurrentTrack(track: Track, playing: Boolean, toggle: () -> Unit) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().heightIn(min = queueRowHeight).testTag("queue-current"),
        verticalAlignment = Alignment.CenterVertically) {
        TrackTile(size = 48.dp, cornerRadius = 4.dp)
        QueueTrackText(track, colors.Accent, Modifier.weight(1f)
            .semantics { contentDescription = "Morceau en cours : ${track.title}" }, emphasized = true)
        MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play, if (playing) "Pause" else "Lecture", toggle,
            modifier = Modifier.drawBehind { drawCircle(colors.Soft, radius = 16.dp.toPx()) }, iconSize = 18.dp)
    }
}

@Composable
private fun QueueTrackText(track: Track, titleColor: androidx.compose.ui.graphics.Color, modifier: Modifier,
    emphasized: Boolean = false) {
    Column(modifier.padding(start = 12.dp, end = 4.dp)) {
        BasicText(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(color = titleColor, fontSize = 16.sp,
                fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Normal))
        track.artist?.let {
            BasicText(it, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = SuiteColors.current().Muted, fontSize = 13.sp))
        }
    }
}

@Composable
private fun ColumnScope.UpcomingTracks(entries: List<QueueEntry<Track>>, move: (Int, Int) -> Unit) {
    val colors = SuiteColors.current()
    var drag by remember { mutableStateOf<QueueDrag?>(null) }
    val rowPixels = with(LocalDensity.current) { queueRowHeight.toPx() }
    val sourceIndex = entries.indexOfFirst { it.id == drag?.id }
    LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("up-next")) {
        if (entries.isEmpty()) item { BasicText("File vide", style = TextStyle(color = colors.Ink)) }
        itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
            val dragging = drag?.id == entry.id
            val targetOffset = drag?.rowOffset(index, sourceIndex, entries.lastIndex, rowPixels) ?: 0f
            val offset = animatedQueueOffset(targetOffset, dragging, sourceIndex >= 0)
            QueueRow(entry, dragging, offset,
                startDrag = { drag = QueueDrag(entry.id) },
                shift = { drag = drag?.shift(entry.id, it) },
                finish = { commit ->
                    drag?.takeIf { it.id == entry.id }?.let { active ->
                        if (commit) active.drop(entries, rowPixels)?.let { move(entry.id, it) }
                        drag = null
                    }
                })
        }
    }
}

@Composable
private fun animatedQueueOffset(target: Float, dragging: Boolean, hasSource: Boolean): Float {
    val shifted by animateFloatAsState(target,
        if (dragging || !hasSource) snap() else tween(150), label = "queue row shift")
    return if (dragging) target else shifted
}

@Composable
internal fun TrackActions(track: Track, enqueue: () -> Unit, openQueue: () -> Unit) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        TrackTile(size = 48.dp, cornerRadius = 4.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            BasicText(track.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = TextStyle(color = colors.Ink, fontSize = 18.sp))
            track.artist?.let {
                BasicText(it, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(color = colors.Muted, fontSize = 13.sp))
            }
        }
    }
    Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.Line))
    TrackAction(SuiteIcons.Add, "Ajouter à la file d’attente", enqueue)
    TrackAction(R.drawable.ic_music_queue, "Ouvrir la file d’attente", openQueue)
}

@Composable
private fun TrackAction(icon: Int, label: String, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = action),
        verticalAlignment = Alignment.CenterVertically) {
        SuiteIcon(icon)
        BasicText(label, Modifier.padding(start = 12.dp), style = TextStyle(color = SuiteColors.current().Ink, fontSize = 16.sp))
    }
}

@Composable
private fun TrackTile(size: Dp = 44.dp, cornerRadius: Dp = 0.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(cornerRadius)).background(SuiteColors.current().Soft),
        contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.ic_music_eighth_note), contentDescription = null,
            modifier = Modifier.size(24.dp), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(SuiteColors.current().Muted))
    }
}

@Composable
private fun QueueRow(entry: QueueEntry<Track>, dragging: Boolean, offset: Float,
    startDrag: () -> Unit, shift: (Float) -> Unit, finish: (Boolean) -> Unit) {
    val start by rememberUpdatedState(startDrag)
    val moveBy by rememberUpdatedState(shift)
    val end by rememberUpdatedState(finish)
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().height(queueRowHeight)
        .zIndex(if (dragging) 1f else 0f)
        .graphicsLayer { translationY = offset }
        .background(if (dragging) colors.Soft else musicPanelSurface()),
        verticalAlignment = Alignment.CenterVertically) {
        TrackTile(size = 48.dp, cornerRadius = 4.dp)
        QueueTrackText(entry.track, colors.Ink, Modifier.weight(1f))
        Box(Modifier.size(48.dp)
            .semantics { contentDescription = "Déplacer ${entry.track.title}" }
            .pointerInput(entry.id) {
                detectVerticalDragGestures(
                    onDragStart = { start() },
                    onDragEnd = { end(true) },
                    onDragCancel = { end(false) },
                ) { change, delta -> change.consume(); moveBy(delta) }
            }, contentAlignment = Alignment.Center) {
            SuiteIcon(SuiteIcons.Menu)
        }
    }
}
