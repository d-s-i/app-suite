package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class MonthEventsTest {
    private val day = LocalDate.of(2027, 2, 6)
    private val events = (1..18).map { CalendarEvent(id = it.toLong(), title = "E%02d".format(it), date = day) }

    @Test fun protonMonthBarsKeepOneMultidayBandPerWeekAndSeparateOverlaps() {
        val week = weekDates(day)
        val vacation = CalendarEvent(id = 20, title = "Vacation", date = day.minusDays(1), endDate = day.plusDays(1))
        val exam = CalendarEvent(id = 21, title = "Exam", date = day)
        val layout = monthWeekBars(listOf(vacation, exam), week, slots = 3)
        assertEquals(2, layout.visible.size)
        assertEquals(listOf(4, 5, 6), (layout.visible.single { it.event.id == 20L }.startColumn..layout.visible.single { it.event.id == 20L }.endColumn).toList())
        assertEquals(0, layout.visible.single { it.event.id == 20L }.slot)
        assertEquals(1, layout.visible.single { it.event.id == 21L }.slot)
        assertEquals(0, layout.hidden[day])
    }

    @Test fun multidayBarContinuesOnNextWeekWithOneTitlePerRow() {
        val bar = CalendarEvent(id = 31, title = "Holiday", date = LocalDate.of(2027, 1, 31), endDate = LocalDate.of(2027, 2, 2))
        val first = monthWeekBars(listOf(bar), weekDates(bar.date), slots = 2)
        val second = monthWeekBars(listOf(bar), weekDates(bar.date.plusDays(1)), slots = 2)
        assertEquals(6..6, first.visible.single().startColumn..first.visible.single().endColumn)
        assertEquals(0..1, second.visible.single().startColumn..second.visible.single().endColumn)
    }

    @Test fun monthBarsPreserveOverflowAccountingAndTheFirstVisibleTitle() {
        val layout = monthWeekBars(events, weekDates(day), slots = 3)
        assertEquals(listOf("E01", "E02"), layout.visible.map { it.event.title })
        assertEquals(16, layout.hidden[day])
        assertEquals(18, layout.visible.count { day in it.event.date..it.event.endDate } + layout.hidden.getValue(day))
    }

    @Test fun populatedCellShowsARealTitleAndAccountsForEveryHiddenEvent() {
        val cell = monthEventSummary(events, day, slots = 3)
        assertEquals(listOf("E01", "E02"), cell.visible.map { it.title })
        assertEquals(16, cell.hidden)
        assertEquals(18, cell.visible.size + cell.hidden)
        assertEquals(events.map { it.id }.size, events.map { it.id }.distinct().size)
    }

    @Test fun oneOrTwoLinesNeverHideTheOnlyVisibleTitle() {
        for (slots in 1..2) {
            val cell = monthEventSummary(events, day, slots)
            assertEquals(listOf("E01"), cell.visible.map { it.title })
            assertEquals(17, cell.hidden)
        }
    }

    @Test fun noOverflowWhenEverythingFitsAndNoGhostEventsOnOtherDates() {
        assertEquals(0, monthEventSummary(events, day, slots = 18).hidden)
        assertEquals(18, monthEventSummary(events, day, slots = 18).visible.size)
        assertTrue(monthEventSummary(events, day.minusDays(1), slots = 3).visible.isEmpty())
        assertEquals(0, monthEventSummary(events, day.minusDays(1), slots = 3).hidden)
    }

    @Test fun simultaneousTimedEventsRemainDistinctAndAllDayRangeIsInclusive() {
        val simultaneous = listOf(
            CalendarEvent(id = 71, title = "Alpha", date = day, time = LocalTime.of(9, 30)),
            CalendarEvent(id = 72, title = "Beta", date = day, time = LocalTime.of(9, 30)),
            CalendarEvent(id = 73, title = "Picnic", date = day.minusDays(1), endDate = day),
        )
        assertEquals(listOf(71L, 72L, 73L), monthEventSummary(simultaneous, day, slots = 3).visible.map { it.id })
        assertEquals(0, monthEventSummary(simultaneous, day, slots = 3).hidden)
        assertEquals(listOf(73L), monthEventSummary(simultaneous, day.minusDays(1), slots = 3).visible.map { it.id })
        assertTrue(monthEventSummary(simultaneous, day.plusDays(1), slots = 3).visible.isEmpty())
    }
}
