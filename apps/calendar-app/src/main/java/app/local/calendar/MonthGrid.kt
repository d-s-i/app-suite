package app.local.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

internal data class MonthEventSummary(val visible: List<CalendarEvent>, val hidden: Int)

internal data class MonthWeekBar(val event: CalendarEvent, val startColumn: Int, val endColumn: Int, val slot: Int)
internal data class MonthWeekBars(val visible: List<MonthWeekBar>, val hidden: Map<LocalDate, Int>)

/** Reserve one slot across every covered date so a multiday occurrence keeps one continuous weekly bar. */
internal fun monthWeekBars(events: List<CalendarEvent>, week: List<LocalDate>, slots: Int): MonthWeekBars {
    require(week.size == 7 && slots >= 2)
    val occupied = mutableListOf<MutableSet<Int>>()
    val bars = events.mapNotNull { event -> columnsInWeek(event, week)?.let { event to it } }
        .sortedWith(compareBy({ it.first.date }, { it.first.time ?: LocalTime.MIN }, { it.first.id }))
        .map { (event, columns) ->
            val slot = firstFreeBarSlot(columns, occupied)
            if (slot == occupied.size) occupied.add(mutableSetOf())
            occupied[slot].addAll(columns)
            MonthWeekBar(event, columns.first, columns.last, slot)
        }
    val capacity = monthVisibleCapacity(bars, slots)
    return MonthWeekBars(bars.filter { it.slot < capacity }, week.withIndex().associate { (index, day) ->
        day to bars.count { index in it.startColumn..it.endColumn && it.slot >= capacity }
    })
}

private fun firstFreeBarSlot(columns: IntRange, occupied: List<Set<Int>>): Int =
    occupied.indexOfFirst { taken -> columns.none(taken::contains) }.takeIf { it >= 0 } ?: occupied.size

private fun columnsInWeek(event: CalendarEvent, week: List<LocalDate>): IntRange? {
    val covered = week.indices.filter { event.occursOn(week[it]) }
    return covered.takeIf { it.isNotEmpty() }?.let { it.first()..it.last() }
}

private fun monthVisibleCapacity(bars: List<MonthWeekBar>, slots: Int): Int =
    if (bars.any { it.slot >= slots }) slots - 1 else slots

internal fun monthEventSummary(events: List<CalendarEvent>, day: LocalDate, slots: Int): MonthEventSummary {
    val onDay = events.filter { it.occursOn(day) }
    val capacity = slots.coerceAtLeast(2)
    val visible = onDay.take(if (onDay.size > capacity) capacity - 1 else capacity)
    return MonthEventSummary(visible, onDay.size - visible.size)
}

/** Month presentation adapted from © Proton Technologies AG, Proton Calendar 2.34.2
 * customView/MonthView.kt (GPL-3.0-or-later). See THIRD_PARTY_PROTON_RENDERING.md. */
@Composable
internal fun MonthGrid(month: YearMonth, today: LocalDate, locale: Locale, modifier: Modifier = Modifier,
    onDate: (LocalDate) -> Unit, events: List<CalendarEvent> = emptyList(),
    onEvent: (CalendarEvent) -> Unit = {}) {
    val dates = remember(month) { monthDates(month) }
    val density = LocalDensity.current
    val titleStyle = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    val measurer = rememberTextMeasurer()
    val rowHeight = with(density) {
        maxOf(16.dp, measurer.measure(AnnotatedString("E18"), titleStyle, maxLines = 1).size.height.toDp() + 2.dp)
    }
    Column(modifier.fillMaxWidth()) {
        MonthWeekdayHeaders(locale)
        MonthWeekRows(dates, month, today, locale, rowHeight, titleStyle, events, onDate, onEvent, Modifier.weight(1f))
    }
}
