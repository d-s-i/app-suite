package app.local.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class RecurrenceTest {
    private fun date(value: String) = LocalDate.parse(value)
    private val first = date("2027-01-30")
    private fun course(start: LocalDate = first, end: LocalTime = LocalTime.of(10, 0), rule: RecurrenceRule) =
        CalendarEvent(id = 42, title = "Course", date = start, time = LocalTime.of(9, 0),
            originZone = "UTC", endDate = start, endTime = end, recurrence = rule)

    @Test fun displayWindowsUseThePhoneZoneWithoutMovingAllDayDates() {
        val jan15 = LocalDate.parse("2027-01-15")
        val dentist = requireNotNull(validateEvent("Dentist", jan15.toString(), false, "09:00", zone = "Europe/Paris"))
        val picnic = requireNotNull(validateEvent("Picnic", jan15.toString(), true, "", zone = "Europe/Paris"))
        val zone = java.time.ZoneId.of("Pacific/Honolulu")
        assertEquals(listOf("Dentist"), eventsForDisplay(listOf(dentist, picnic), jan15.minusDays(1), jan15.minusDays(1), zone)
            .map { it.title })
        assertEquals(listOf("Picnic"), eventsForDisplay(listOf(dentist, picnic), jan15, jan15, zone)
            .map { it.title })
        val shifted = eventsForDisplay(listOf(dentist), jan15.minusDays(1), jan15.minusDays(1), zone).single()
        assertEquals(LocalTime.of(22, 0), shifted.time)
        assertEquals("Europe/Paris", shifted.originZone)
    }

    @Test fun openDetailsReprojectsFromStoredEventWithoutChangingItsOrigin() {
        val date = LocalDate.parse("2027-01-15")
        val stored = requireNotNull(validateEvent("Dentist", date.toString(), false, "09:00",
            zone = "Europe/Paris")).copy(id = 17)
        val openInParis = stored.inDisplayZone(java.time.ZoneId.of("Europe/Paris"))
        val honolulu = detailsForDisplay(listOf(stored), openInParis, java.time.ZoneId.of("Pacific/Honolulu"))
        assertEquals(date.minusDays(1), honolulu.date)
        assertEquals(LocalTime.of(22, 0), honolulu.time)
        assertEquals("Europe/Paris", honolulu.originZone)
        assertEquals(openInParis, detailsForDisplay(emptyList(), openInParis, java.time.ZoneId.of("Europe/Paris")))
        val first = LocalDate.parse("2027-06-01")
        val series = CalendarEvent(id = 18, title = "Course", date = first, time = LocalTime.of(9, 0),
            recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val nominal = first.plusDays(1)
        val second = series.occurrencesIn(nominal, nominal).single()
        val changed = series.withOccurrenceEdit(nominal, second.copy(title = "Custom"))
        val open = changed.occurrencesIn(nominal, nominal).single()
        val reprojected = detailsForDisplay(listOf(changed), open, java.time.ZoneId.of("America/New_York"))
        assertEquals("Custom", reprojected.title)
        assertEquals(nominal, reprojected.nominalDate)
        assertEquals(LocalTime.of(5, 0), reprojected.time)
    }

    @Test fun unboundedParisWeeklyClockConvertsToNewYorkOnBothSidesOfDst() {
        val first = date("2027-03-21")
        val series = requireNotNull(validateEvent("Course", first.toString(), false, "09:00",
            zone = "Europe/Paris")).copy(recurrence = RecurrenceRule(RecurrenceUnit.Weeks, 1))
        val displayed = eventsForDisplay(listOf(series), first, first.plusDays(21),
            java.time.ZoneId.of("America/New_York"))
        assertEquals(listOf(first, first.plusDays(7), first.plusDays(14), first.plusDays(21)), displayed.map { it.date })
        assertEquals(listOf(4, 3, 3, 3), displayed.map { it.time?.hour })
        assertEquals(listOf(5, 4, 4, 4), displayed.map { it.endTime?.hour })
        assertEquals(List(4) { 60L }, displayed.map { it.elapsedMinutes })
    }

    @Test fun chosenTwoHourParisRuleStillLastsTwoHoursAcrossTheSpringGap() {
        val first = date("2027-03-21")
        val series = requireNotNull(validateEvent("Course", first.toString(), false, "01:30",
            zone = "Europe/Paris", endDateInput = first.toString(), endTimeInput = "03:30"))
            .copy(recurrence = RecurrenceRule(RecurrenceUnit.Weeks, 1))
        val displayed = eventsForDisplay(listOf(series), first, first.plusDays(21),
            java.time.ZoneId.of("Europe/Paris"))
        assertEquals(List(4) { LocalTime.of(1, 30) }, displayed.map { it.time })
        assertEquals(listOf(LocalTime.of(3, 30), LocalTime.of(4, 30), LocalTime.of(3, 30), LocalTime.of(3, 30)),
            displayed.map { it.endTime })
        assertEquals(List(4) { 120L }, displayed.map { it.elapsedMinutes })
    }

    @Test fun newRuleWithoutEndingContinuesWhileLegacyFiniteRuleKeepsItsBound() {
        val open = requireNotNull(validateRecurrence("days", "1", "never", "", first))
        assertNull(open.until)
        assertNull(open.count)
        assertEquals(4, course(rule = open).occurrencesIn(first, first.plusDays(3)).size)
        val legacy = requireNotNull(validateRecurrence("days", "1", "count", "3", first))
        assertEquals(3, course(rule = legacy).occurrencesIn(first, first.plusDays(3)).size)
    }

    @Test fun cancellingOnlyOneNominalDateDoesNotExtendOrReplaceTheSeries() {
        val open = requireNotNull(validateRecurrence("days", "1", "never", "", first))
        val cancelled = course(rule = open).copy(cancelledDates = setOf(first.plusDays(2)))
        assertEquals(listOf(first, first.plusDays(1), first.plusDays(3), first.plusDays(4)),
            cancelled.occurrencesIn(first, first.plusDays(4)).map { it.date })
        val legacy = requireNotNull(validateRecurrence("days", "1", "count", "3", first))
        assertEquals(listOf(first, first.plusDays(1)),
            course(rule = legacy).copy(cancelledDates = setOf(first.plusDays(2)))
                .occurrencesIn(first, first.plusDays(4)).map { it.date })
    }

    @Test fun legacyFiniteRuleEndingLabelsRemainDistinctFromUnboundedRules() {
        assertEquals("Never", RecurrenceRule(RecurrenceUnit.Days, 1).endingLabel())
        assertEquals("Until 2027-02-05", RecurrenceRule(RecurrenceUnit.Days, 1,
            until = date("2027-02-05")).endingLabel())
        assertEquals("After 3 occurrences", RecurrenceRule(RecurrenceUnit.Days, 1,
            count = 3).endingLabel())
    }

    @Test fun singleStepRuleUsesSingularLabels() {
        assertEquals("Every day", requireNotNull(validateRecurrence("days", "1", "never", "", first)).label())
        assertEquals("Every week", requireNotNull(validateRecurrence("weeks", "1", "never", "", first)).label())
    }

    @Test fun dailyCountIncludesFirstAndCrossesMonthWithoutExtraStart() {
        val rule = requireNotNull(validateRecurrence("days", "3", "count", "3", first))
        val event = course(rule = rule)
        val occurrences = event.occurrencesIn(first, date("2027-02-08"))
        assertEquals(listOf("2027-01-30", "2027-02-02", "2027-02-05"), occurrences.map { it.date.toString() })
        assertEquals(listOf(42L, 42L, 42L), occurrences.map { it.id })
        assertTrue(event.occurrencesIn(date("2027-02-08"), date("2027-02-08")).isEmpty())
    }

    @Test fun twoWeekCountCrossesYearsAndDailyLeapDayRemainsADate() {
        val weekStart = date("2027-12-27")
        val weeks = requireNotNull(validateRecurrence("weeks", "2", "count", "3", weekStart))
        assertEquals(listOf("2027-12-27", "2028-01-10", "2028-01-24"),
            course(weekStart, rule = weeks).occurrencesIn(weekStart, date("2028-02-07")).map { it.date.toString() })
        val leapStart = date("2028-02-28")
        val days = requireNotNull(validateRecurrence("days", "1", "count", "3", leapStart))
        assertEquals(listOf("2028-02-28", "2028-02-29", "2028-03-01"),
            course(leapStart, rule = days).occurrencesIn(leapStart, date("2028-03-02")).map { it.date.toString() })
    }

    @Test fun inclusiveUntilAndNeverAreBoundedByTheVisibleWindow() {
        val until = requireNotNull(validateRecurrence("days", "3", "date", "2027-02-05", first))
        assertEquals(listOf("2027-01-30", "2027-02-02", "2027-02-05"),
            course(rule = until).occurrencesIn(first, date("2027-02-08")).map { it.date.toString() })
        val never = requireNotNull(validateRecurrence("days", "1", "never", "", date("2027-01-01")))
        assertEquals(listOf("2030-01-01", "2030-01-02", "2030-01-03"),
            course(date("2027-01-01"), rule = never).occurrencesIn(date("2030-01-01"), date("2030-01-03")).map { it.date.toString() })
        assertNull(never.until)
        assertNull(never.count)
    }

    @Test fun invalidIntervalsCountsAndEndingBeforeFirstAreRejected() {
        for (invalid in listOf("0", "-1", "", "1.5")) {
            assertNull("Interval $invalid", validateRecurrence("days", invalid, "never", "", first))
            assertNull("Count $invalid", validateRecurrence("days", "1", "count", invalid, first))
        }
        assertNull(validateRecurrence("days", "1", "date", "2027-01-29", first))
        assertNull(validateRecurrence("weeks", "1", "date", "invalid", first))
        assertNull(validateRecurrence("months", "1", "never", "", first))
    }

    @Test fun monthlyDayClampsWithoutDriftingAndContinuesBeyondTheOldEndingCheckpoint() {
        val rule = RecurrenceRule(RecurrenceUnit.Months, 1, monthTarget = MonthlyTarget(dayOfMonth = 31))
        val event = CalendarEvent(title = "Course", date = date("2027-01-30"), recurrence = rule)
        assertEquals(listOf("2027-01-31", "2027-02-28", "2027-03-31", "2027-04-30", "2027-05-31", "2027-06-30"),
            event.occurrencesIn(date("2027-01-30"), date("2027-06-30")).map { it.date.toString() })
        assertEquals("Every month on day 31", rule.label())
        assertEquals(listOf(date("2027-05-31")), event.occurrencesIn(date("2027-05-01"), date("2027-05-31")).map { it.date })
    }

    @Test fun monthlyTargetExactlyOnTheLowerBoundStartsInTheSameMonth() {
        val first = date("2027-01-31")
        val series = CalendarEvent(title = "Course", date = first,
            recurrence = RecurrenceRule(RecurrenceUnit.Months, 1, monthTarget = MonthlyTarget(dayOfMonth = 31)))
        assertEquals(first, series.firstOccurrenceDate())
        assertEquals(listOf(first, date("2027-02-28")),
            series.occurrencesIn(first, date("2027-02-28")).map { it.date })
    }

    @Test fun monthlyLowerBoundFindsFirstMatchAndAnchorsIntervalsThere() {
        val rule = RecurrenceRule(RecurrenceUnit.Months, 2, monthTarget = MonthlyTarget(ordinal = 1, weekday = DayOfWeek.MONDAY))
        val event = CalendarEvent(title = "Course", date = date("2027-01-20"), recurrence = rule)
        assertEquals(date("2027-02-01"), event.firstOccurrenceDate())
        assertTrue(event.occurrencesIn(date("2027-01-20"), date("2027-01-31")).isEmpty())
        assertEquals(listOf("2027-02-01", "2027-04-05", "2027-06-07", "2027-08-02"),
            event.occurrencesIn(date("2027-02-01"), date("2027-08-04")).map { it.date.toString() })
        assertEquals("Every 2 months on the first Monday", rule.label())
    }

    @Test fun missingFifthWeekdayFallsBackToLastWithoutRewritingTheTarget() {
        val rule = RecurrenceRule(RecurrenceUnit.Months, 1, monthTarget = MonthlyTarget(ordinal = 5, weekday = DayOfWeek.MONDAY))
        val event = CalendarEvent(title = "Course", date = date("2027-02-01"), recurrence = rule)
        assertEquals(listOf("2027-02-22", "2027-03-29", "2027-04-26"),
            event.occurrencesIn(date("2027-02-01"), date("2027-04-30")).map { it.date.toString() })
        assertEquals(5, rule.monthTarget?.ordinal)
        assertEquals("Every month on the fifth Monday", rule.label())
        val last = event.copy(recurrence = RecurrenceRule(RecurrenceUnit.Months, 1,
            monthTarget = MonthlyTarget(ordinal = -1, weekday = DayOfWeek.FRIDAY)))
        assertEquals(listOf("2027-02-26", "2027-03-26"),
            last.occurrencesIn(date("2027-02-01"), date("2027-03-31")).map { it.date.toString() })
    }

    @Test fun monthlyFirstMatchCarriesThreeInclusiveDatesAcrossUnboundedSeries() {
        val start = date("2027-01-20")
        val event = CalendarEvent(title = "Course", date = start, endDate = start.plusDays(2),
            recurrence = RecurrenceRule(RecurrenceUnit.Months, 2,
                monthTarget = MonthlyTarget(ordinal = 1, weekday = DayOfWeek.MONDAY)))
        assertEquals(listOf("2027-02-01", "2027-04-05", "2027-06-07", "2027-08-02"),
            event.occurrencesIn(date("2027-02-01"), date("2027-08-04")).map { it.date.toString() })
        assertEquals(listOf("2027-02-03", "2027-04-07", "2027-06-09", "2027-08-04"),
            event.occurrencesIn(date("2027-02-01"), date("2027-08-04")).map { it.endDate.toString() })
        assertTrue(event.occurrencesIn(date("2027-08-05"), date("2027-08-05")).isEmpty())
    }

    @Test fun monthlyInputAcceptsTwelveCalendarMonthsButRejectsInvalidIntervals() {
        val target = MonthlyTarget(dayOfMonth = 31)
        assertEquals(RecurrenceRule(RecurrenceUnit.Months, 12, monthTarget = target),
            validateMonthlyRecurrence("12", target))
        for (invalid in listOf("0", "-1", "1.5", "")) assertNull(validateMonthlyRecurrence(invalid, target))
        assertNull(validateMonthlyRecurrence("1", null))
    }

    @Test fun monthlyTargetsRejectMissingOrInvalidPatternsWithoutChangingLegacyDayRules() {
        assertThrows(IllegalArgumentException::class.java) { RecurrenceRule(RecurrenceUnit.Months, 1) }
        assertThrows(IllegalArgumentException::class.java) { MonthlyTarget(dayOfMonth = 0) }
        assertThrows(IllegalArgumentException::class.java) { MonthlyTarget(ordinal = 0, weekday = DayOfWeek.MONDAY) }
        assertThrows(IllegalArgumentException::class.java) { MonthlyTarget(dayOfMonth = 31, ordinal = 1, weekday = DayOfWeek.MONDAY) }
        assertEquals(listOf(first, first.plusDays(1), first.plusDays(2)),
            course(rule = RecurrenceRule(RecurrenceUnit.Days, 1, count = 3))
                .occurrencesIn(first, first.plusDays(4)).map { it.date })
    }

    @Test fun selectedTwoHourDurationPropagatesAndMidnightEndIsExclusive() {
        val rule = requireNotNull(validateRecurrence("days", "1", "count", "3", first))
        val twoHours = course(end = LocalTime.of(11, 0), rule = rule).occurrencesIn(first, date("2027-02-02"))
        assertEquals(listOf("2027-01-30", "2027-01-31", "2027-02-01"), twoHours.map { it.date.toString() })
        assertTrue(twoHours.all { it.endTime == LocalTime.of(11, 0) && it.endDate == it.date })
        val night = CalendarEvent(title = "Night", date = first, time = LocalTime.of(23, 0), originZone = "UTC",
            endDate = first.plusDays(1), endTime = LocalTime.MIDNIGHT, recurrence = rule)
        val next = night.occurrencesIn(first.plusDays(1), first.plusDays(1))
        assertEquals(1, next.size)
        assertEquals(first.plusDays(1), next.single().date)
        assertFalse(next.single().occursOn(first.plusDays(2)))
    }
}
