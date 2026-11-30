package app.local.calendar

import app.suite.design.SuiteColors
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.proton.core.compose.theme.ProtonTheme

internal fun timeGridInitialHour(now: ZonedDateTime, dates: List<LocalDate>, dayView: Boolean): Float? =
    if (now.toLocalDate() !in dates) null else if (dayView) dayInitialHour(now.toLocalTime())
    else (timeOfDayHours(now.toLocalTime()) - 2).coerceAtLeast(0f)

internal data class GridSegment(val from: Offset, val to: Offset)

internal fun gridSegments(gutter: Float, width: Float, height: Float, hourHeight: Float,
    tickWidth: Float, columns: Int, dayView: Boolean, strokeInset: Float): List<GridSegment> = buildList {
    for (hour in 1..23) {
        val y = hour * hourHeight
        add(GridSegment(Offset(gutter, y), Offset(width, y)))
        if (dayView) add(GridSegment(Offset(gutter - tickWidth, y), Offset(gutter, y)))
    }
    val dayWidth = (width - gutter) / columns
    for (day in 0 until columns) {
        val x = if (day == 0) gutter - strokeInset else gutter + day * dayWidth
        add(GridSegment(Offset(x, 0f), Offset(x, height)))
    }
}

@Composable
internal fun GridLines(dates: List<LocalDate>, axisWidth: Dp, hourHeight: Float, dayView: Boolean) {
    val line = SuiteColors.current().Line
    Canvas(Modifier.fillMaxSize()) {
        gridSegments(axisWidth.toPx(), size.width, size.height, hourHeight, 10.dp.toPx(), dates.size,
            dayView, 0.5.dp.toPx()).forEach { drawLine(line, it.from, it.to, 1.dp.toPx()) }
    }
}

@Composable
internal fun HourLabels(environment: CalendarEnvironment, axisWidth: Dp, hourLabelHeight: Dp, hourStyle: TextStyle) {
    for (hour in 1..23) {
        val top = 60.dp * hour - hourLabelHeight / 2
        BasicText(hourLabel(hour, environment.is24Hour, environment.locale),
            Modifier.width(axisWidth).offset(y = top).padding(horizontal = 10.dp).testTag("hour-$hour"),
            style = hourStyle.copy(textAlign = TextAlign.End), softWrap = false, maxLines = 1)
    }
}

internal fun blockTag(block: TimedEventBlock, dayView: Boolean): String =
    if (dayView || block.date == block.event.date) "event-${block.event.id}" else "event-${block.event.id}-${block.date}"
internal fun blockStartTime(block: TimedEventBlock): LocalTime =
    if (block.date == block.event.date) requireNotNull(block.event.time) else LocalTime.MIDNIGHT

/** Chip styling follows Proton's Apache-2.0 WeekView concept; drawing remains native Compose. */
@Composable
internal fun EventBlocks(events: List<CalendarEvent>, dates: List<LocalDate>, columnWidth: Dp,
    axisWidth: Dp, dayView: Boolean, onEvent: (CalendarEvent) -> Unit) {
    val blocks = remember(events, dates) { timedEventBlocks(events, dates) }
    blocks.forEach { TimedChip(it, columnWidth, axisWidth, dayView, onEvent) }
}

@Composable
private fun TimedChip(block: TimedEventBlock, columnWidth: Dp, axisWidth: Dp, dayView: Boolean,
    onEvent: (CalendarEvent) -> Unit) {
    val colors = SuiteColors.current()
    val width = columnWidth / block.laneCount
    val x = axisWidth + columnWidth * block.column + width * block.lane + 1.dp
    val y = block.startMinute.dp + 2.dp
    Box(Modifier.offset(x = x, y = y).width(width - 2.dp)
        .height((block.durationMinutes.dp - 4.dp).coerceAtLeast(12.dp))
        .background(colors.Accent, RoundedCornerShape(4.dp))
        .clickable { onEvent(block.event) }
        .testTag(blockTag(block, dayView))
        .semantics { contentDescription = "${block.event.title} at ${block.date} ${block.event.time}" }) {
        Box(Modifier.align(Alignment.CenterStart).width(3.dp).fillMaxHeight()
            .background(ProtonTheme.colors.brandDarken20, RoundedCornerShape(4.dp)))
        BasicText("${blockStartTime(block)}  ${block.event.title}",
            Modifier.fillMaxSize().clickable { onEvent(block.event) }.padding(start = 4.dp, top = 2.dp, end = 2.dp),
            style = TextStyle(color = Color.White, fontSize = 12.sp), maxLines = 2)
    }
}

private fun nowDotRadius(dayView: Boolean): Dp = if (dayView) 5.dp else 4.dp

@Composable
internal fun NowIndicator(dates: List<LocalDate>, now: ZonedDateTime, axisWidth: Dp,
    columnWidth: Dp, dayView: Boolean) {
    val todayIndex = dates.indexOf(now.toLocalDate())
    val accent = SuiteColors.current().Accent
    if (todayIndex >= 0) {
        Canvas(Modifier.offset(x = axisWidth + columnWidth * todayIndex,
            y = 60.dp * timeOfDayHours(now.toLocalTime())).width(columnWidth).height(2.dp)
            .testTag("now-indicator").semantics { contentDescription = "Current time ${now.toLocalTime()}" }) {
            drawLine(accent, Offset.Zero, Offset(size.width, 0f), 2.dp.toPx())
            drawCircle(accent, nowDotRadius(dayView).toPx(), Offset.Zero)
        }
    }
}
