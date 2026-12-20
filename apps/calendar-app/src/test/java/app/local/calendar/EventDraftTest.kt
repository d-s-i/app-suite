package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class EventDraftTest {
    @Test fun eventDatesUseReadableLocaleLabelsInsteadOfRawIsoStrings() {
        assertEquals("Saturday 6 February 2027", eventDateLabel("2027-02-06", java.util.Locale.US, false))
        assertEquals("sam. 6 févr. 2027", eventDateLabel("2027-02-06", java.util.Locale.FRANCE, true).lowercase(java.util.Locale.FRANCE))
        assertEquals("invalid", eventDateLabel("invalid", java.util.Locale.US, false))
        assertEquals("09:30", eventTimeLabel("09:30", java.util.Locale.US, true))
        assertEquals("9:30 AM", eventTimeLabel("09:30", java.util.Locale.US, false))
    }

    @Test fun editorDatesMatchTheReferenceStyleWithoutHidingOtherYears() {
        val today = LocalDate.of(2027, 1, 20)
        assertEquals("Saturday, 6 February", eventEditorDateLabel("2027-02-06", java.util.Locale.US, today, false))
        assertEquals("Saturday, 6 February", eventEditorDateLabel("2027-02-06", java.util.Locale.US, today, true))
        assertEquals("Sun, 6 Feb 2028", eventEditorDateLabel("2028-02-06", java.util.Locale.US, today, true))
        assertEquals("samedi, 6 février", eventEditorDateLabel("2027-02-06", java.util.Locale.FRANCE, today, false).lowercase(java.util.Locale.FRANCE))
        assertEquals("invalid", eventEditorDateLabel("invalid", java.util.Locale.US, today, true))
    }

    @Test fun defaultDateFollowsTheCurrentOrDisplayedPeriod() {
        val today = LocalDate.parse("2027-01-20")
        assertEquals(LocalDate.parse("2027-02-06"), creationDate(CalendarView.Day, LocalDate.parse("2027-02-06"), YearMonth.of(2027, 2), today))
        assertEquals(today, creationDate(CalendarView.Month, today, YearMonth.of(2027, 1), today))
        assertEquals(LocalDate.parse("2027-02-01"), creationDate(CalendarView.Month, today, YearMonth.of(2027, 2), today))
        assertEquals(today, creationDate(CalendarView.Week, LocalDate.parse("2027-01-18"), YearMonth.of(2027, 1), today))
        assertEquals(LocalDate.parse("2027-02-01"), creationDate(CalendarView.Week, LocalDate.parse("2027-02-01"), YearMonth.of(2027, 2), today))
    }

    @Test fun blankTitlesAndUnconfirmedTimedHoursCannotBeSaved() {
        assertNull(validateEvent("", "2027-02-06", false, "09:30"))
        assertNull(validateEvent("   ", "2027-02-06", false, "09:30"))
        assertNull(validateEvent("Dentist", "2027-02-06", false, ""))
        assertNull(validateEvent("Dentist", "invalid", true, ""))
        assertNull(validateEvent("Dentist", "2027-02-06", false, "24:00"))
    }

    @Test fun timedEventHasOneHourElapsedIntervalAndAllDayHasNoHour() {
        val timed = requireNotNull(validateEvent("Dentist", "2027-02-06", false, "09:30"))
        assertEquals(LocalTime.of(9, 30), timed.time)
        assertEquals(LocalTime.of(10, 30), timed.endTime)
        assertEquals(LocalDate.parse("2027-02-06"), timed.endDate)
        assertEquals("Dentist", timed.title)
        val allDay = requireNotNull(validateEvent("Picnic", "2027-02-06", true, ""))
        assertNull(allDay.time)
        assertNull(allDay.endTime)
    }

    @Test fun userSelectedTimedEndCanSpanDaysAndPersistsAsEntered() {
        val event = requireNotNull(validateEvent("Night", "2027-02-06", false, "23:30", endDateInput = "2027-02-07", endTimeInput = "01:15"))
        assertEquals(LocalDate.parse("2027-02-07"), event.endDate)
        assertEquals(LocalTime.of(1, 15), event.endTime)
        assertEquals(105L, java.time.Duration.between(event.date.atTime(event.time), event.endDate.atTime(event.endTime)).toMinutes())
        assertTrue(event.occursOn(event.endDate))
    }

    @Test fun allDayEndIsInclusiveAndMustNotPrecedeStart() {
        val event = requireNotNull(validateEvent("Picnic", "2027-02-06", true, "", endDateInput = "2027-02-08"))
        assertEquals(LocalDate.parse("2027-02-08"), event.endDate)
        assertTrue(event.occursOn(LocalDate.parse("2027-02-07")))
        assertTrue(event.occursOn(event.endDate))
        assertFalse(event.occursOn(LocalDate.parse("2027-02-09")))
        assertNull(validateEvent("Picnic", "2027-02-06", true, "", endDateInput = "2027-02-05"))
    }

    @Test fun timedEndMustFollowStart() {
        for ((date, time) in listOf("2027-02-06" to "09:30", "2027-02-06" to "09:29", "2027-02-05" to "11:30"))
            assertNull(validateEvent("Dentist", "2027-02-06", false, "09:30", endDateInput = date, endTimeInput = time))
    }

    @Test fun invalidEditorDraftMessagesKeepExistingPriorityAndMode() {
        assertEquals("Title is required", invalidEventMessage("  ", "bad", "bad", false, ""))
        assertEquals("Choose an hour", invalidEventMessage("Dentist", "bad", "bad", false, ""))
        assertEquals("Check the start date", invalidEventMessage("Dentist", "bad", "bad", false, "09:00"))
        assertEquals("Check the end date", invalidEventMessage("Dentist", "2027-02-06", "bad", true, ""))
        assertEquals("End date must not precede start",
            invalidEventMessage("Dentist", "2027-02-06", "2027-02-05", true, ""))
        assertEquals("End must follow start; check dates and hours",
            invalidEventMessage("Dentist", "2027-02-06", "2027-02-06", false, "09:00"))
    }

    @Test fun editorRepeatUnitSwitchKeepsMonthlyInputAndClampsOnlyBoundedChoices() {
        assertEquals("99", adjustedRepeatInterval("99", "months"))
        assertEquals("31", adjustedRepeatInterval("99", "days"))
        assertEquals("5", adjustedRepeatInterval("99", "weeks"))
        assertEquals("1", adjustedRepeatInterval("invalid", "days"))
        assertEquals("3", adjustedRepeatInterval("3", "weeks"))
    }

    @Test fun editorCandidatePreservesIdentityAndRejectsOnlyInvalidRepeatDrafts() {
        val date = "2027-02-06"
        val event = requireNotNull(validateEvent("Course", date, false, "09:00"))
        val target = MonthlyTarget(dayOfMonth = 6)
        val saved = event.copy(id = 17, recurrence = RecurrenceRule(RecurrenceUnit.Days, 1, count = 3))
        assertEquals(event.copy(id = 0, recurrence = null), editorCandidate(event, "none", "1", target, null))
        assertNull(editorCandidate(event, "weeks", "0", target, saved))
        assertEquals(event.copy(id = 17, recurrence = RecurrenceRule(RecurrenceUnit.Weeks, 2, count = 3)),
            editorCandidate(event, "weeks", "2", target, saved))
    }

    @Test fun editorRuleSelectionKeepsLegacyBoundsWithoutAddingNewOnes() {
        val date = LocalDate.parse("2027-01-30")
        val target = MonthlyTarget(dayOfMonth = 31)
        assertNull(selectedEditorRecurrence("none", "invalid", target, date, null))
        assertNull(selectedEditorRecurrence("weeks", "0", target, date, null))
        assertNull(selectedEditorRecurrence("months", "0", target, date, null))
        val open = requireNotNull(selectedEditorRecurrence("months", "2", target, date, null))
        assertEquals(RecurrenceRule(RecurrenceUnit.Months, 2, monthTarget = target), open)
        val legacy = RecurrenceRule(RecurrenceUnit.Days, 1, count = 3)
        assertEquals(RecurrenceRule(RecurrenceUnit.Weeks, 2, count = 3),
            selectedEditorRecurrence("weeks", "2", target, date, legacy))
        val bound = RecurrenceRule(RecurrenceUnit.Days, 1, until = date.plusDays(12))
        assertEquals(RecurrenceRule(RecurrenceUnit.Days, 2, until = date.plusDays(12)),
            selectedEditorRecurrence("days", "2", target, date, bound))
    }

    @Test fun editorProposesOneElapsedHourAcrossMidnightAndDstWithoutChangingInvalidDrafts() {
        assertEquals("2027-02-07" to "00:30", proposedTimedEnd("2027-02-06", "23:30", "UTC"))
        assertEquals("2027-03-28" to "04:30", proposedTimedEnd("2027-03-28", "02:30", "Europe/Paris"))
        assertEquals("2026-10-25" to "02:30", proposedTimedEnd("2026-10-25", "02:30", "Europe/Paris"))
        assertNull(proposedTimedEnd("invalid", "09:30", "UTC"))
        assertNull(proposedTimedEnd("2027-02-06", "invalid", "UTC"))
        assertNull(proposedTimedEnd("2027-02-06", "09:30", "invalid-zone"))
    }

    @Test fun oneHourSavedEndFollowsAnEditedStartButAChosenLongerEndDoesNot() {
        val ordinary = requireNotNull(validateEvent("Dentist", "2027-02-06", false, "09:30"))
        assertTrue(ordinary.hasDefaultTimedEnd())
        assertFalse(ordinary.copy(endDate = LocalDate.parse("2027-02-07"), endTime = LocalTime.of(8, 45)).hasDefaultTimedEnd())
        assertFalse(CalendarEvent(title = "Trip", date = LocalDate.parse("2027-02-06")).hasDefaultTimedEnd())
        val night = requireNotNull(validateEvent("Night", "2027-02-06", false, "23:30"))
        assertTrue(night.hasDefaultTimedEnd())
    }

    @Test fun timedDisplayConvertsInstantsAcrossZonesWithoutRewritingTheOrigin() {
        val paris = requireNotNull(validateEvent("Dentist", "2027-01-15", false, "09:00",
            zone = "Europe/Paris"))
        val newYork = paris.inDisplayZone(java.time.ZoneId.of("America/New_York"))
        assertEquals(LocalDate.parse("2027-01-15"), newYork.date)
        assertEquals(LocalTime.of(3, 0), newYork.time)
        assertEquals(LocalTime.of(4, 0), newYork.endTime)
        assertEquals("Europe/Paris", newYork.originZone)
        assertEquals(LocalTime.of(17, 0), paris.inDisplayZone(java.time.ZoneId.of("Asia/Tokyo")).time)
        val honolulu = paris.inDisplayZone(java.time.ZoneId.of("Pacific/Honolulu"))
        assertEquals(LocalDate.parse("2027-01-14"), honolulu.date)
        assertEquals(LocalTime.of(22, 0), honolulu.time)
        val picnic = requireNotNull(validateEvent("Picnic", "2027-01-15", true, "", zone = "Europe/Paris"))
        assertEquals(picnic.date, picnic.inDisplayZone(java.time.ZoneId.of("Pacific/Kiritimati")).date)
    }

    @Test fun aGapKeepsTheRequestedClockButDisplaysTheShiftedFirstStart() {
        val gap = requireNotNull(validateEvent("Course", "2027-03-28", false, "02:30",
            zone = "Europe/Paris"))
        assertEquals(LocalTime.of(2, 30), gap.time)
        assertEquals(60L, gap.elapsedMinutes)
        assertEquals(LocalTime.of(3, 30), gap.inDisplayZone(java.time.ZoneId.of("Europe/Paris")).time)
        assertEquals(LocalTime.of(4, 30), gap.inDisplayZone(java.time.ZoneId.of("Europe/Paris")).endTime)
        assertEquals(LocalTime.of(1, 30), gap.inDisplayZone(java.time.ZoneId.of("UTC")).time)
    }

    @Test fun aChosenFoldEndKeepsItsLaterInstantAfterReopenFormatting() {
        val fold = requireNotNull(validateEvent("Night", "2026-10-25", false, "02:30", zone = "Europe/Paris",
            endDateInput = "2026-10-25", endTimeInput = "02:30"))
        assertEquals(60L, fold.elapsedMinutes)
        assertEquals(LocalTime.of(0, 30), fold.inDisplayZone(java.time.ZoneId.of("UTC")).time)
        assertEquals(LocalTime.of(1, 30), fold.inDisplayZone(java.time.ZoneId.of("UTC")).endTime)
    }

    @Test fun gapAndFoldResolutionIsReportedWithoutChangingTheRequestedInput() {
        val gapStart = requireNotNull(eventResolution("2027-03-28", "02:30", "2027-03-28", "04:30", "Europe/Paris"))
        assertEquals(LocalTime.of(3, 30), gapStart.adjustedStart)
        assertNull(gapStart.adjustedEnd)
        assertFalse(gapStart.secondFoldEnd)
        val gapEnd = requireNotNull(eventResolution("2027-03-28", "01:30", "2027-03-28", "02:30", "Europe/Paris"))
        assertNull(gapEnd.adjustedStart)
        assertEquals(LocalTime.of(3, 30), gapEnd.adjustedEnd)
        val foldedEnd = requireNotNull(eventResolution("2026-10-25", "02:30", "2026-10-25", "02:30", "Europe/Paris"))
        assertTrue(foldedEnd.secondFoldEnd)
        assertNull(eventResolution("2026-10-25", "03:00", "2026-10-25", "02:30", "Europe/Paris"))
    }

    @Test fun invalidOrEarlierGapResolvedEndIsNotSaved() {
        assertNull(validateEvent("Night", "2027-03-28", false, "04:00", zone = "Europe/Paris",
            endDateInput = "2027-03-28", endTimeInput = "02:30"))
        assertNull(validateEvent("Night", "2027-03-28", false, "01:30", zone = "Europe/Paris",
            endDateInput = "invalid", endTimeInput = "03:30"))
        assertNull(validateEvent("Night", "2027-03-28", false, "01:30", zone = "Europe/Paris",
            endDateInput = "2027-03-29", endTimeInput = null))
    }

    @Test fun exactMidnightEndDoesNotOccupyNextDay() {
        val event = requireNotNull(validateEvent("Night", "2027-02-06", false, "23:00"))
        assertFalse(event.occursOn(LocalDate.parse("2027-02-07")))
    }

    @Test fun crossingMidnightStillLastsAnHour() {
        val event = requireNotNull(validateEvent("Night", "2027-02-06", false, "23:30"))
        assertEquals(LocalDate.parse("2027-02-07"), event.endDate)
        assertEquals(LocalTime.of(0, 30), event.endTime)
    }

    @Test fun relativeLabelCoversTodayTomorrowAndYesterday() {
        val today = LocalDate.parse("2028-02-15")
        assertEquals("Today", relativeEventDateLabel(today, today, Locale.ENGLISH))
        assertEquals("Tomorrow", relativeEventDateLabel(today.plusDays(1), today, Locale.ENGLISH))
        assertEquals("Yesterday", relativeEventDateLabel(today.minusDays(1), today, Locale.ENGLISH))
    }

    @Test fun relativeLabelUsesCountdownForUpToAWeek() {
        val today = LocalDate.parse("2028-02-15")
        for (days in 2L..7L) {
            assertEquals("In $days days", relativeEventDateLabel(today.plusDays(days), today, Locale.ENGLISH))
        }
    }

    @Test fun relativeLabelFallsBackToFullDateBeyondAWeekOrBeforeYesterday() {
        val today = LocalDate.parse("2028-02-15")
        assertEquals("Wednesday 23 February 2028", relativeEventDateLabel(today.plusDays(8), today, Locale.ENGLISH))
        assertEquals("Monday 7 February 2028", relativeEventDateLabel(today.minusDays(8), today, Locale.ENGLISH))
    }

    @Test fun daysUntilIsZeroForSameDayAndNegativeForPastDates() {
        val today = LocalDate.parse("2028-02-15")
        assertEquals(0L, daysUntil(today, today))
        assertEquals(1L, daysUntil(today.plusDays(1), today))
        assertEquals(-1L, daysUntil(today.minusDays(1), today))
        assertEquals(30L, daysUntil(today.plusDays(30), today))
    }
}
