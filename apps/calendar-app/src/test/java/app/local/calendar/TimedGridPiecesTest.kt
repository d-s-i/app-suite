package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class TimedGridPiecesTest {
    private val day = LocalDate.parse("2027-02-06")
    private val now = ZonedDateTime.parse("2027-02-06T10:30:00Z")

    @Test fun visibleTodayUsesTheSameDayOrWeekScrollOrigin() {
        assertNull(timeGridInitialHour(now, listOf(day.plusDays(1)), true))
        assertEquals(dayInitialHour(now.toLocalTime()), timeGridInitialHour(now, listOf(day), true))
        assertEquals((timeOfDayHours(now.toLocalTime()) - 2).coerceAtLeast(0f),
            timeGridInitialHour(now, listOf(day), false))
    }

    @Test fun gridSegmentsRetainHourRulesTicksAndDateDividers() {
        val week = gridSegments(gutter = 20f, width = 100f, height = 1440f,
            hourHeight = 60f, tickWidth = 10f, columns = 2, dayView = false, strokeInset = 0.5f)
        assertEquals(25, week.size)
        assertEquals(20f, week.first().from.x, 0.001f)
        assertEquals(60f, week.first().from.y, 0.001f)
        assertEquals(19.5f, week[23].from.x, 0.001f)
        assertEquals(60f, week[24].from.x, 0.001f)
        val daySegments = gridSegments(20f, 100f, 1440f, 60f, 10f, 2, true, 0.5f)
        assertEquals(48, daySegments.size)
        assertEquals(10f, daySegments[1].from.x, 0.001f)
    }

    @Test fun spanningEventKeepsItsDayTagAndMidnightLabel() {
        val event = CalendarEvent(id = 42, title = "Night", date = day,
            time = LocalTime.of(23, 30), endDate = day.plusDays(1), endTime = LocalTime.of(1, 0))
        val first = TimedEventBlock(event, day, 0, 1410, 30, 0, 1)
        val next = first.copy(date = day.plusDays(1), column = 1, startMinute = 0)
        assertEquals("event-42", blockTag(first, false))
        assertEquals("event-42", blockTag(next, true))
        assertEquals("event-42-${day.plusDays(1)}", blockTag(next, false))
        assertEquals(event.time, blockStartTime(first))
        assertEquals(LocalTime.MIDNIGHT, blockStartTime(next))
    }
}
