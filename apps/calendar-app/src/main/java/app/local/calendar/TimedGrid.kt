package app.local.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZonedDateTime

@Composable
internal fun TimeGrid(dates: List<LocalDate>, now: ZonedDateTime, environment: CalendarEnvironment, todayRequest: Int,
    onPeriod: (Int) -> Unit, dayView: Boolean, axisWidth: Dp, hourStyle: TextStyle, hourLabelHeight: Dp,
    modifier: Modifier, events: List<CalendarEvent>, onEvent: (CalendarEvent) -> Unit) {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val hourHeight = with(density) { 60.dp.toPx() }
    LaunchedEffect(dates, todayRequest) {
        timeGridInitialHour(now, dates, dayView)?.let { scroll.scrollTo((it * hourHeight).toInt()) }
    }
    Box(modifier.fillMaxWidth().horizontalPaging(dates, onPeriod).testTag("time-viewport")) {
        BoxWithConstraints(Modifier.fillMaxWidth().verticalScroll(scroll).testTag("time-grid")) {
            val columnWidth = (maxWidth - axisWidth) / dates.size
            Box(Modifier.fillMaxWidth().height(1440.dp)) {
                Spacer(Modifier.width(axisWidth).fillMaxHeight().testTag("time-axis"))
                GridLines(dates, axisWidth, hourHeight, dayView)
                HourLabels(environment, axisWidth, hourLabelHeight, hourStyle)
                EventBlocks(events, dates, columnWidth, axisWidth, dayView, onEvent)
                NowIndicator(dates, now, axisWidth, columnWidth, dayView)
            }
        }
    }
}
