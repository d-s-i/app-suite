package app.local.audiobook

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import app.suite.design.SuiteColors
import app.suite.design.SuitePalette

@Composable
internal fun PlayerTimeline(book: AudioBook, position: Long, onSeek: (Long) -> Unit, onPreview: (Long?) -> Unit) {
    val colors = SuiteColors.current()
    val seek by rememberUpdatedState(onSeek)
    val preview by rememberUpdatedState(onPreview)
    val duration = book.duration
    val fraction = progressFraction(position, duration)
    val modifier = Modifier.fillMaxWidth().height(48.dp).testTag("progress")
    val input = if (!timelineCanSeek(book)) modifier else modifier
        .timelineGestures(book.id, duration, { seek(it) }, { preview(it) })
        .semantics {
            contentDescription = "Position de lecture"
            progressBarRangeInfo = ProgressBarRangeInfo(position.toFloat(), 0f..duration.toFloat())
            setProgress { requested ->
                seek(requested.toLong().coerceIn(0L, duration))
                true
            }
        }
    Spacer(Modifier.height(16.dp))
    Canvas(input) { drawTimeline(fraction, colors) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Label(formatDuration(position), Modifier.testTag("elapsed"), 14, secondary = true)
        Label(formatDuration(duration), Modifier.testTag("total-duration"), 14, secondary = true)
    }
}

private fun Modifier.timelineGestures(bookId: String, duration: Long, seek: (Long) -> Unit, preview: (Long?) -> Unit): Modifier =
    pointerInput(bookId, duration) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val radius = 6.dp.toPx()
            val width = size.width.toFloat()
            preview(timelineSeekPosition(down.position.x, width, duration, radius))
            do {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                val target = timelineSeekPosition(change.position.x, width, duration, radius)
                preview(target)
                change.consume()
                if (!change.pressed) seek(target)
            } while (change.pressed)
            preview(null)
        }
    }

private fun DrawScope.drawTimeline(fraction: Float, colors: SuitePalette) {
    val radius = 6.dp.toPx()
    val start = radius
    val end = (size.width - radius).coerceAtLeast(start)
    val x = start + (end - start) * fraction
    val y = size.height / 2f
    drawLine(colors.Line, Offset(start, y), Offset(end, y), 4.dp.toPx(), cap = StrokeCap.Round)
    if (fraction > 0f) drawLine(colors.Accent, Offset(start, y), Offset(x, y), 4.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(colors.Accent, radius, Offset(x, y))
}
