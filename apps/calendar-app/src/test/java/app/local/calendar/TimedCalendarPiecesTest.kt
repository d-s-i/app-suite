package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test
import app.suite.design.SuiteColors

class TimedCalendarPiecesTest {
    private val saturday = LocalDate.parse("2027-02-06")

    @Test fun timedDatesKeepDayAndContainingWeekSelection() {
        assertEquals(listOf(saturday), timedDates(CalendarView.Day, saturday))
        assertEquals(weekDates(saturday), timedDates(CalendarView.Week, saturday))
        assertEquals(SuiteColors.Accent, selectedHeaderColor(true, SuiteColors.Accent, SuiteColors.Ink))
        assertEquals(SuiteColors.Ink, selectedHeaderColor(false, SuiteColors.Accent, SuiteColors.Ink))
    }

    @Test fun allDayEntriesKeepLiteralCoveredDatesAndExcludeTimedEvents() {
        val picnic = CalendarEvent(id = 2, title = "Picnic", date = saturday, endDate = saturday.plusDays(2))
        val timed = CalendarEvent(id = 3, title = "Dentist", date = saturday, time = LocalTime.of(9, 0))
        assertEquals(listOf(picnic), visibleAllDayEvents(listOf(picnic, timed), listOf(saturday)))
        assertEquals(listOf(picnic), visibleAllDayEvents(listOf(picnic, timed), listOf(saturday.plusDays(1))))
        assertTrue(visibleAllDayEvents(listOf(picnic, timed), listOf(saturday.minusDays(1))).isEmpty())
    }
}
