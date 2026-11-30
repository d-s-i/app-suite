package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class TimedCalendarTest {
    @Test fun timedEventsUseHourPositionsAndOverlappingLanesWithoutMerging() {
        val date = LocalDate.parse("2027-02-06")
        val events = listOf(
            CalendarEvent(id = 1, title = "Alpha", date = date, time = LocalTime.of(9, 30)),
            CalendarEvent(id = 2, title = "Beta", date = date, time = LocalTime.of(9, 30)),
            CalendarEvent(id = 3, title = "Later", date = date, time = LocalTime.of(11, 0)),
        )
        val blocks = timedEventBlocks(events, listOf(date))
        assertEquals(listOf(1L, 2L, 3L), blocks.map { it.event.id })
        assertEquals(listOf(570, 570, 660), blocks.map { it.startMinute })
        assertEquals(listOf(60, 60, 60), blocks.map { it.durationMinutes })
        assertEquals(listOf(0, 1, 0), blocks.map { it.lane })
        assertEquals(listOf(2, 2, 1), blocks.map { it.laneCount })
    }

    @Test fun adjacentEventsDoNotWidenTheEarlierNonOverlappingBlock() {
        val date = LocalDate.parse("2027-02-06")
        val first = CalendarEvent(id = 1, title = "First", date = date,
            time = LocalTime.of(9, 0), endTime = LocalTime.of(10, 0))
        val next = CalendarEvent(id = 2, title = "Next", date = date,
            time = LocalTime.of(10, 0), endTime = LocalTime.of(11, 0))
        val overlap = next.copy(id = 3, title = "Overlap")
        val blocks = timedEventBlocks(listOf(first, next, overlap), listOf(date))
        assertEquals(listOf(1, 2, 2), blocks.map { it.laneCount })
        assertEquals(listOf(0, 0, 1), blocks.map { it.lane })
    }

    @Test fun exactlyFinishedLanesAreReusedWhetherTheyAreFirstOrSecond() {
        val date = LocalDate.parse("2027-02-06")
        fun event(id: Long, hour: Int, minute: Int, endHour: Int, endMinute: Int) =
            CalendarEvent(id = id, title = "Event $id", date = date,
                time = LocalTime.of(hour, minute), endTime = LocalTime.of(endHour, endMinute))
        val firstLane = timedEventBlocks(listOf(event(1, 9, 0, 10, 0), event(2, 9, 0, 11, 0),
            event(3, 10, 0, 11, 0)), listOf(date))
        assertEquals(listOf(0, 1, 0), firstLane.map { it.lane })
        assertEquals(listOf(2, 2, 2), firstLane.map { it.laneCount })
        val secondLane = timedEventBlocks(listOf(event(4, 9, 0, 11, 0), event(5, 9, 30, 10, 0),
            event(6, 10, 0, 11, 0)), listOf(date))
        assertEquals(listOf(0, 1, 1), secondLane.map { it.lane })
        assertEquals(listOf(2, 2, 2), secondLane.map { it.laneCount })
    }

    @Test fun zeroLengthLegacyFragmentsNeverProduceAVisibleTimedChip() {
        val date = LocalDate.parse("2027-02-06")
        val zero = CalendarEvent(id = 4, title = "Invalid legacy", date = date,
            time = LocalTime.of(9, 0), endTime = LocalTime.of(9, 0))
        assertTrue(timedEventBlocks(listOf(zero), listOf(date)).isEmpty())
    }

    @Test fun allDayAndUnoccupiedDatesCannotCreateTimedBlocks() {
        val date = LocalDate.parse("2027-02-06")
        val allDay = CalendarEvent(title = "Picnic", date = date)
        val tomorrow = CalendarEvent(title = "Later", date = date.plusDays(1), time = LocalTime.of(9, 0))
        assertTrue(timedEventBlocks(listOf(allDay, tomorrow), listOf(date)).isEmpty())
    }

    @Test fun aFoldEndWithTheSameDisplayedClockStillHasAPositiveVisibleBlock() {
        val date = LocalDate.parse("2026-10-25")
        val fold = requireNotNull(validateEvent("Night", date.toString(), false, "02:30",
            zone = "Europe/Paris", endDateInput = date.toString(), endTimeInput = "02:30"))
            .copy(id = 8).inDisplayZone(java.time.ZoneId.of("Europe/Paris"))
        assertEquals(LocalTime.of(2, 30), fold.time)
        assertEquals(LocalTime.of(2, 30), fold.endTime)
        val block = timedEventBlocks(listOf(fold), listOf(date)).single()
        assertEquals(150, block.startMinute)
        assertEquals(60, block.durationMinutes)
    }

    @Test fun oneElapsedMinuteAcrossTheFoldStillCreatesOnePositiveBlock() {
        val date = LocalDate.parse("2026-10-25")
        val event = requireNotNull(validateEvent("Minute", date.toString(), false, "02:59",
            zone = "Europe/Paris", endDateInput = date.toString(), endTimeInput = "02:00"))
            .inDisplayZone(java.time.ZoneId.of("Europe/Paris"))
        assertEquals(1L, event.elapsedMinutes)
        val block = timedEventBlocks(listOf(event), listOf(date)).single()
        assertEquals(179, block.startMinute)
        assertEquals(1, block.durationMinutes)
    }

    @Test fun springGapKeepsTheDisplayedWallClockSpanNotTheElapsedDuration() {
        val date = LocalDate.parse("2027-03-28")
        val event = requireNotNull(validateEvent("Gap", date.toString(), false, "01:30",
            zone = "Europe/Paris", endDateInput = date.toString(), endTimeInput = "03:30"))
            .inDisplayZone(java.time.ZoneId.of("Europe/Paris"))
        assertEquals(60L, event.elapsedMinutes)
        val block = timedEventBlocks(listOf(event), listOf(date)).single()
        assertEquals(90, block.startMinute)
        assertEquals(120, block.durationMinutes)
    }

    @Test fun midnightCrossingHasOneSegmentPerOccupiedDayAndNoExtraMidnightDate() {
        val start = LocalDate.parse("2027-02-06")
        val night = CalendarEvent(id = 4, title = "Night", date = start, time = LocalTime.of(23, 30),
            endDate = start.plusDays(1), endTime = LocalTime.of(0, 30))
        val exact = night.copy(id = 5, endTime = LocalTime.MIDNIGHT)
        val blocks = timedEventBlocks(listOf(night, exact), listOf(start, start.plusDays(1)))
        assertEquals(listOf(start, start, start.plusDays(1)), blocks.map { it.date })
        assertEquals(listOf(1410, 1410, 0), blocks.map { it.startMinute })
        assertEquals(listOf(30, 30, 30), blocks.map { it.durationMinutes })
        assertEquals(listOf(4L, 5L, 4L), blocks.map { it.event.id })
    }
    @Test fun weekStartsMondayAndContainsTheSelectedSunday() {
        val dates = weekDates(LocalDate.parse("2028-02-20"))
        assertEquals(LocalDate.parse("2028-02-14"), dates.first())
        assertEquals(LocalDate.parse("2028-02-20"), dates.last())
        assertEquals(7, dates.size)
    }
    @Test fun weekCanSpanLeapDayAndAnotherMonth() {
        assertEquals(LocalDate.parse("2028-03-05"), weekDates(LocalDate.parse("2028-02-29")).last())
    }
    @Test fun weekCanSpanAnotherYear() {
        assertEquals(LocalDate.parse("2027-12-27"), weekDates(LocalDate.parse("2028-01-01")).first())
    }
    @Test fun hourLabelsRespectDeviceFormat() {
        assertEquals("13:00", hourLabel(13, true, Locale.US))
        assertEquals("1 PM", hourLabel(13, false, Locale.US))
        assertEquals("12 AM", hourLabel(0, false, Locale.US))
        assertEquals("12 PM", hourLabel(12, false, Locale.US))
    }
    @Test fun dayInitiallyShowsOneHourBeforeNow() {
        assertEquals(11.5f, dayInitialHour(LocalTime.of(12, 30)), 0f)
    }
    @Test fun dayInitialHourDoesNotGoBeforeMidnight() {
        assertEquals(0f, dayInitialHour(LocalTime.of(0, 45)), 0f)
    }
    @Test fun dayInitialHourPreservesLateMinutes() {
        assertEquals(22f + 59f / 60, dayInitialHour(LocalTime.of(23, 59)), 0.001f)
    }
    @Test fun timePositionIncludesMinutesNotJustHours() {
        assertEquals(12.5f, timeOfDayHours(LocalTime.of(12, 30)), 0f)
        assertEquals(23f + 59f / 60, timeOfDayHours(LocalTime.of(23, 59)), 0.001f)
    }
}
