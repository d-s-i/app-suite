package app.local.calendar

import app.suite.design.SuiteColors
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.TextStyle as DateTextStyle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.proton.core.compose.theme.ProtonTheme

internal fun timedDates(view: CalendarView, selected: LocalDate): List<LocalDate> =
    if (view == CalendarView.Day) listOf(selected) else weekDates(selected)
internal fun selectedHeaderColor(selected: Boolean, active: Color, inactive: Color): Color =
    if (selected) active else inactive
internal fun visibleAllDayEvents(events: List<CalendarEvent>, dates: List<LocalDate>): List<CalendarEvent> =
    events.filter { event -> event.time == null && dates.any(event::occursOn) }

@Composable
internal fun TimedDateHeaders(dayView: Boolean, dates: List<LocalDate>, selected: LocalDate,
    now: ZonedDateTime, environment: CalendarEnvironment, axisWidth: Dp, measurer: TextMeasurer,
    headerDividers: Modifier, onDayHeader: (LocalDate) -> Unit) {
    if (dayView) DayDateHeader(selected, now, environment, axisWidth, measurer, headerDividers, onDayHeader)
    else WeekDateHeaders(dates, now, environment, axisWidth, headerDividers, onDayHeader)
}

@Composable
private fun DayDateHeader(selected: LocalDate, now: ZonedDateTime, environment: CalendarEnvironment,
    axisWidth: Dp, measurer: TextMeasurer, headerDividers: Modifier, onDayHeader: (LocalDate) -> Unit) {
    val colors = SuiteColors.current()
    val today = selected == now.toLocalDate()
    val weekday = selected.dayOfWeek.getDisplayName(DateTextStyle.SHORT, environment.locale)
    val weekdayStyle = TextStyle(color = selectedHeaderColor(today, colors.Accent, colors.Muted),
        fontSize = 12.sp, fontWeight = FontWeight.Medium)
    val dateStyle = TextStyle(color = selectedHeaderColor(today, colors.Accent, colors.Ink),
        fontSize = 16.sp, fontWeight = FontWeight.Medium)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val weekdayHeight = with(density) { measurer.measure(AnnotatedString(weekday), weekdayStyle).size.height.toDp() }
    val dateHeight = with(density) { measurer.measure(AnnotatedString(selected.dayOfMonth.toString()), dateStyle).size.height.toDp() }
    val squareTop = 12.dp + weekdayHeight + 2.dp
    val headerHeight = weekdayHeight + dateHeight + 27.dp
    Box(Modifier.fillMaxWidth().height(headerHeight).testTag("date-headers").then(headerDividers)) {
        Box(Modifier.width(axisWidth).fillMaxHeight().testTag("day-header-$selected")
            .clickable { onDayHeader(selected) }.drawBehind {
                if (today) drawRoundRect(colors.Accent,
                    topLeft = Offset((size.width - 24.dp.toPx()) / 2, squareTop.toPx()),
                    size = Size(24.dp.toPx(), 24.dp.toPx()), cornerRadius = CornerRadius(5.dp.toPx()),
                    style = Stroke(1.5.dp.toPx()))
            }) {
            BasicText(weekday, Modifier.align(Alignment.TopCenter).offset(y = 12.dp).testTag("day-weekday"), style = weekdayStyle)
            BasicText(selected.dayOfMonth.toString(), Modifier.align(Alignment.TopCenter)
                .offset(y = squareTop + 12.dp - dateHeight / 2).testTag("day-number"), style = dateStyle)
        }
    }
}

@Composable
private fun WeekDateHeaders(dates: List<LocalDate>, now: ZonedDateTime, environment: CalendarEnvironment,
    axisWidth: Dp, headerDividers: Modifier, onDayHeader: (LocalDate) -> Unit) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().height(56.dp).testTag("date-headers").then(headerDividers),
        verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(axisWidth))
        dates.forEach { date ->
            val today = date == now.toLocalDate()
            Column(Modifier.weight(1f).fillMaxHeight().testTag("day-header-$date")
                .clickable { onDayHeader(date) }, horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                BasicText(date.dayOfWeek.getDisplayName(DateTextStyle.SHORT, environment.locale),
                    style = TextStyle(color = colors.Muted, fontSize = 11.sp))
                BasicText(date.dayOfMonth.toString(), Modifier.padding(top = 3.dp),
                    style = TextStyle(color = selectedHeaderColor(today, colors.Accent, colors.Ink),
                        fontSize = 17.sp, fontWeight = FontWeight.Medium))
            }
        }
    }
}

@Composable
internal fun TimedAllDayEvents(events: List<CalendarEvent>, dates: List<LocalDate>, dayView: Boolean,
    axisWidth: Dp, onEvent: (CalendarEvent) -> Unit) {
    val allDayEvents = visibleAllDayEvents(events, dates)
    if (allDayEvents.isNotEmpty()) AllDayContents(allDayEvents, dates, dayView, axisWidth, onEvent)
}

@Composable
private fun AllDayContents(events: List<CalendarEvent>, dates: List<LocalDate>, dayView: Boolean,
    axisWidth: Dp, onEvent: (CalendarEvent) -> Unit) {
    if (dayView) DayAllDayEntries(events, axisWidth, onEvent)
    else WeekAllDayBars(events, dates, axisWidth, onEvent)
}

@Composable
private fun DayAllDayEntries(events: List<CalendarEvent>, axisWidth: Dp, onEvent: (CalendarEvent) -> Unit) {
    val colors = SuiteColors.current()
    val sideStrip = ProtonTheme.colors.brandDarken20
    Column(Modifier.fillMaxWidth().heightIn(max = 260.dp).verticalScroll(rememberScrollState()).testTag("day-events")) {
        events.forEach { event ->
            Box(Modifier.fillMaxWidth().padding(start = axisWidth, top = 2.dp, bottom = 2.dp)
                .heightIn(min = 28.dp).background(colors.Accent, RoundedCornerShape(4.dp))
                .clickable { onEvent(event) }.testTag("event-${event.id}"), contentAlignment = Alignment.CenterStart) {
                Canvas(Modifier.matchParentSize()) {
                    drawRoundRect(sideStrip, size = Size(3.dp.toPx(), size.height), cornerRadius = CornerRadius(4.dp.toPx()))
                }
                BasicText("All day  ${event.title}", Modifier.padding(start = 6.dp, top = 5.dp, bottom = 5.dp),
                    style = TextStyle(color = Color.White, fontSize = 12.sp))
            }
        }
    }
}

/** Reuses Month's weekly span planner; bars cover only the occupied dates in Week. */
@Composable
private fun WeekAllDayBars(events: List<CalendarEvent>, dates: List<LocalDate>, axisWidth: Dp,
    onEvent: (CalendarEvent) -> Unit) {
    val colors = SuiteColors.current()
    val sideStrip = ProtonTheme.colors.brandDarken20
    val bars = monthWeekBars(events, dates, events.size + 1).visible
    val rowHeight = 28.dp
    val totalHeight = rowHeight * (bars.maxOf { it.slot } + 1)
    Box(Modifier.fillMaxWidth().height(totalHeight.coerceAtMost(260.dp))
        .verticalScroll(rememberScrollState()).testTag("day-events")) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(totalHeight).drawBehind {
            val gutter = axisWidth.toPx()
            val width = (size.width - gutter) / 7
            for (day in 0..7) {
                val x = gutter + day * width
                drawLine(colors.Line, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            }
            drawLine(colors.Line, Offset(0f, size.height - 1.dp.toPx() / 2),
                Offset(size.width, size.height - 1.dp.toPx() / 2), 1.dp.toPx())
        }) {
            val dayWidth = (maxWidth - axisWidth) / 7
            bars.forEach { bar -> WeekAllDayBar(bar, dates, axisWidth, dayWidth, rowHeight, sideStrip, onEvent) }
        }
    }
}

@Composable
private fun WeekAllDayBar(bar: MonthWeekBar, dates: List<LocalDate>, axisWidth: Dp, dayWidth: Dp,
    rowHeight: Dp, sideStrip: Color, onEvent: (CalendarEvent) -> Unit) {
    val colors = SuiteColors.current()
    val start = dates[bar.startColumn]
    val end = dates[bar.endColumn]
    Box(Modifier.offset(x = axisWidth + dayWidth * bar.startColumn + 1.dp, y = rowHeight * bar.slot + 2.dp)
        .width(dayWidth * (bar.endColumn - bar.startColumn + 1) - 2.dp)
        .height(rowHeight - 4.dp).background(colors.Accent, RoundedCornerShape(4.dp))
        .clickable { onEvent(bar.event) }.testTag("event-${bar.event.id}")
        .semantics { contentDescription = "${bar.event.title}, $start through $end" }, contentAlignment = Alignment.CenterStart) {
        Canvas(Modifier.matchParentSize()) {
            drawRoundRect(sideStrip, size = Size(3.dp.toPx(), size.height), cornerRadius = CornerRadius(4.dp.toPx()))
        }
        BasicText(bar.event.title, Modifier.padding(start = 6.dp, end = 2.dp),
            style = TextStyle(color = Color.White, fontSize = 12.sp),
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}
