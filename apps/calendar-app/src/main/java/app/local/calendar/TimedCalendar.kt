package app.local.calendar

import app.suite.design.SuiteColors
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime

@Composable
internal fun calendarNow(clock: Clock): ZonedDateTime {
    var now by remember(clock) { mutableStateOf(ZonedDateTime.now(clock)) }
    DisposableEffect(clock) {
        val handler = Handler(Looper.getMainLooper())
        val tick = object : Runnable {
            override fun run() {
                now = ZonedDateTime.now(clock)
                handler.postDelayed(this, 60_000L - Math.floorMod(clock.millis(), 60_000L))
            }
        }
        handler.postDelayed(tick, 60_000L - Math.floorMod(clock.millis(), 60_000L))
        onDispose { handler.removeCallbacks(tick) }
    }
    return now
}

@Composable
internal fun TimedCalendar(
    view: CalendarView,
    selected: LocalDate,
    now: ZonedDateTime,
    environment: CalendarEnvironment,
    onDayHeader: (LocalDate) -> Unit,
    onPeriod: (Int) -> Unit,
    todayRequest: Int,
    modifier: Modifier = Modifier,
    events: List<CalendarEvent> = emptyList(),
    onEvent: (CalendarEvent) -> Unit = {},
) {
    val colors = SuiteColors.current()
    val dayView = view == CalendarView.Day
    val dates = timedDates(view, selected)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val hourStyle = TextStyle(color = selectedHeaderColor(dayView, colors.Ink, colors.Muted), fontSize = 12.sp)
    val hourLayouts = (1..23).map { measurer.measure(AnnotatedString(hourLabel(it, environment.is24Hour, environment.locale)), hourStyle, softWrap = false, maxLines = 1) }
    // Round each padding independently, just like Modifier.padding. Adding 20dp before
    // rounding can lose a pixel at fractional densities and wrap the final digit.
    val sidePaddingPx = with(density) { 10.dp.roundToPx() }
    val axisWidth = with(density) { (hourLayouts.maxOf { it.size.width } + sidePaddingPx * 2).toDp() }
    val hourLabelHeight = with(density) { hourLayouts.maxOf { it.size.height }.toDp() }
    val headerDividers = Modifier.drawBehind {
        val stroke = 1.dp.toPx()
        val axis = axisWidth.toPx() - stroke / 2
        val bottom = size.height - stroke / 2
        drawLine(colors.Line, Offset(axis, 0f), Offset(axis, size.height), stroke)
        drawLine(colors.Line, Offset(0f, bottom), Offset(size.width, bottom), stroke)
    }
    Column(modifier.fillMaxWidth()) {
        TimedDateHeaders(dayView, dates, selected, now, environment, axisWidth, measurer,
            headerDividers, onDayHeader)
        TimedAllDayEvents(events, dates, dayView, axisWidth, onEvent)
        TimeGrid(dates, now, environment, todayRequest, onPeriod, dayView, axisWidth, hourStyle, hourLabelHeight,
            Modifier.weight(1f), events.filter { it.time != null }, onEvent)
    }
}
