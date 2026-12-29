package app.local.music

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import kotlin.math.abs

@Composable
internal fun PlaybackTimeline(modifier: Modifier, sourceKey: Any, positionMs: Long, durationMs: Long,
    label: String, thumbRadius: Dp, stroke: Dp, rail: Color, fill: Color, onSeek: ((Long) -> Unit)? = null) {
    val duration = durationMs.coerceAtLeast(0L)
    val position = positionMs.coerceIn(0L, duration)
    val fraction = if (duration > 0) position.toFloat() / duration else 0f
    val seek by rememberUpdatedState(onSeek)
    val interactive = onSeek != null && duration > 0
    val input = if (interactive) Modifier.timelineGestures(sourceKey, duration, thumbRadius) { seek?.invoke(it) }
        else Modifier
    Canvas(modifier.then(input).semantics {
        contentDescription = label
        progressBarRangeInfo = if (duration > 0) ProgressBarRangeInfo(position.toFloat(), 0f..duration.toFloat())
            else ProgressBarRangeInfo.Indeterminate
        if (interactive) setProgress { requested ->
            seek?.invoke(requested.toLong().coerceIn(0L, duration))
            true
        }
    }) {
        val radius = thumbRadius.toPx()
        val end = (size.width - radius).coerceAtLeast(radius)
        val start = Offset(radius, center.y)
        val thumb = Offset(radius + (end - radius) * fraction, center.y)
        drawLine(rail, start, Offset(end, center.y), stroke.toPx(), StrokeCap.Round)
        if (fraction > 0f) drawLine(fill, start, thumb, stroke.toPx(), StrokeCap.Round)
        drawCircle(fill, radius, thumb)
    }
}

private fun Modifier.timelineGestures(sourceKey: Any, duration: Long, thumbRadius: Dp, onSeek: (Long) -> Unit): Modifier =
    pointerInput(sourceKey, duration, thumbRadius) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val inset = thumbRadius.toPx()
            var dragging = false
            do {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) break
                val delta = change.position - down.position
                if (!dragging && delta.getDistance() > viewConfiguration.touchSlop) {
                    if (abs(delta.y) > abs(delta.x)) break // Let the reader scroll vertically.
                    dragging = true
                }
                if (!change.pressed) onSeek(timelineTarget(change.position.x, size.width.toFloat(), inset, duration))
                if (dragging || !change.pressed) change.consume()
            } while (change.pressed)
        }
    }

internal fun timelineTarget(x: Float, width: Float, inset: Float, duration: Long): Long {
    val usableWidth = width - 2 * inset
    if (usableWidth <= 0f || duration <= 0L) return 0L
    return (((x - inset) / usableWidth).coerceIn(0f, 1f) * duration).toLong()
}
