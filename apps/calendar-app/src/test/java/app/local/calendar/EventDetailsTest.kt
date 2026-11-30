package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class EventDetailsTest {
    @Test fun singleAllDayDateIsReadableWithoutDuplicateRange() {
        val event = CalendarEvent(title = "Picnic", date = LocalDate.of(2027, 2, 6))
        assertEquals("Saturday 6 February 2027", eventDetailsDate(event, Locale.US))
        assertEquals("All day", eventDetailsTime(event, Locale.US, true))
    }

    @Test fun allDayRangeShowsBothInclusiveCalendarDates() {
        val event = CalendarEvent(title = "Trip", date = LocalDate.of(2027, 2, 6), endDate = LocalDate.of(2027, 2, 8))
        assertEquals("Saturday 6 February 2027 – Monday 8 February 2027", eventDetailsDate(event, Locale.US))
        assertEquals("All day", eventDetailsTime(event, Locale.US, true))
    }

    @Test fun sameDayTimedIntervalDoesNotRepeatItsCalendarDate() {
        val event = CalendarEvent(title = "Dentist", date = LocalDate.of(2027, 2, 6),
            time = LocalTime.of(9, 30), endTime = LocalTime.of(10, 30), originZone = "UTC")
        assertEquals("Saturday 6 February 2027", eventDetailsDate(event, Locale.US))
        assertEquals("09:30 – 10:30", eventDetailsTime(event, Locale.US, true))
    }

    @Test fun detailsOmitTheOriginZoneWithoutChangingTheEvent() {
        val event = CalendarEvent(title = "Visit", date = LocalDate.of(2027, 2, 6),
            time = LocalTime.of(8, 0), endTime = LocalTime.of(9, 0), originZone = "Europe/Paris")
        assertEquals("08:00 – 09:00", eventDetailsTime(event, Locale.US, true))
        assertEquals("Europe/Paris", event.originZone)
    }

    @Test fun detailsPreserveUnboundedAndLegacyFiniteRecurrenceLabels() {
        val start = LocalDate.of(2027, 2, 6)
        assertEquals("Every day", recurrenceSummary(RecurrenceRule(RecurrenceUnit.Days, 1)))
        assertEquals("Every day; After 3 occurrences", recurrenceSummary(RecurrenceRule(RecurrenceUnit.Days, 1, count = 3)))
        assertEquals("Every week; Until 2027-02-20", recurrenceSummary(RecurrenceRule(RecurrenceUnit.Weeks, 1, until = start.plusWeeks(2))))
    }

    @Test fun timedIntervalShowsFullDatesAndClockHoursInBothFormats() {
        val event = CalendarEvent(title = "Dentist", date = LocalDate.of(2027, 2, 6),
            time = LocalTime.of(9, 30), endDate = LocalDate.of(2027, 2, 7), endTime = LocalTime.of(10, 15), originZone = "UTC")
        assertEquals("Saturday 6 February 2027 – Sunday 7 February 2027", eventDetailsDate(event, Locale.US))
        assertEquals("09:30 – 10:15", eventDetailsTime(event, Locale.US, true))
        assertEquals("9:30 AM – 10:15 AM", eventDetailsTime(event, Locale.US, false))
    }
}
