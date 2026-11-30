package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecurringEditsTest {
    @Test fun resetConsentAppliesOnlyToStructuralSeriesEditsWithAffectedExceptions() {
        val first = LocalDate.of(2027, 6, 1)
        val series = CalendarEvent(id = 31, title = "Course", date = first,
            time = LocalTime.of(9, 0), recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val second = requireNotNull(series.inheritedOccurrence(first.plusDays(1)))
        val root = series.withOccurrenceEdit(first.plusDays(1), second.copy(title = "Custom"))
            .copy(cancelledDates = setOf(first.plusDays(3)))
        val selected = requireNotNull(root.inheritedOccurrence(first.plusDays(2)))
        val timeChange = selected.copy(time = LocalTime.of(10, 0), endTime = LocalTime.of(11, 0))
        assertFalse(seriesResetRequired(root, selected, selected.copy(title = "Renamed"), EditScope.WholeSeries))
        assertFalse(seriesResetRequired(root, selected, timeChange, EditScope.ThisOccurrence))
        assertTrue(seriesResetRequired(root, selected, timeChange, EditScope.WholeSeries))
        assertTrue(seriesResetRequired(root, selected, timeChange, EditScope.ThisAndFuture))
        val later = requireNotNull(root.inheritedOccurrence(first.plusDays(4)))
        assertFalse(seriesResetRequired(root, later, later.copy(time = LocalTime.of(10, 0)), EditScope.ThisAndFuture))
        assertFalse(seriesResetRequired(null, selected, timeChange, EditScope.WholeSeries))
        assertFalse(seriesResetRequired(root, null, timeChange, EditScope.WholeSeries))
        assertFalse(seriesResetRequired(root, selected, timeChange, null))
    }

    @Test fun movingOnePositionPreservesNominalIdentityAndTheUnboundedTail() {
        val first = LocalDate.of(2027, 6, 1)
        val nominal = first.plusDays(2)
        val original = CalendarEvent(id = 42, title = "Course", description = "Base", date = first,
            time = LocalTime.of(9, 0), recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val customized = original.copy(title = "Custom", description = "Local", date = first.plusDays(3),
            time = LocalTime.of(11, 0), endDate = first.plusDays(3), endTime = LocalTime.NOON)
        val edited = original.withOccurrenceEdit(nominal, customized)
        val visible = edited.occurrencesIn(first, first.plusDays(6))
        assertEquals(listOf(first, first.plusDays(1), first.plusDays(3), first.plusDays(3),
            first.plusDays(4), first.plusDays(5), first.plusDays(6)), visible.map { it.date })
        assertEquals(listOf("Course", "Course", "Course", "Custom", "Course", "Course", "Course"),
            visible.map { it.title })
        val moved = visible.single { it.title == "Custom" }
        assertEquals(nominal, moved.nominalDate)
        assertEquals(42, moved.id)
        assertEquals("Local", moved.description)
        assertEquals(LocalTime.of(11, 0), moved.time)
        assertEquals(LocalTime.NOON, moved.endTime)
        assertTrue(edited.occurrencesIn(first.plusDays(6), first.plusDays(6)).any { it.time == LocalTime.of(9, 0) })
    }

    @Test fun futureRuleEditsKeepPriorDailyStartsAndContinueWithoutAnEnd() {
        val first = LocalDate.of(2027, 6, 1)
        val base = CalendarEvent(id = 7, title = "Course", date = first, time = LocalTime.of(9, 0),
            recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val boundary = first.plusDays(2)
        val selected = base.occurrencesIn(boundary, boundary).single()
        val future = base.withSeriesEdit(boundary,
            selected.copy(recurrence = RecurrenceRule(RecurrenceUnit.Weeks, 1)), EditScope.ThisAndFuture)
        assertEquals(listOf(1, 2, 3, 10, 17, 24),
            future.occurrencesIn(first, first.plusDays(23)).map { it.date.dayOfMonth })
        assertEquals(listOf(24, 1), future.occurrencesIn(first.plusDays(23), LocalDate.of(2027, 7, 1))
            .map { it.date.dayOfMonth })
        assertEquals(listOf("Every day", "Every week"),
            listOf(future.occurrencesIn(first, first).single().recurrence?.label(),
                future.occurrencesIn(boundary, boundary).single().recurrence?.label()))
    }

    @Test fun twoDayIntervalRetainsTheOriginalStartOrTheFutureBoundary() {
        val first = LocalDate.of(2027, 6, 1)
        val base = CalendarEvent(id = 9, title = "Course", date = first, time = LocalTime.of(9, 0),
            recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val boundary = first.plusDays(2)
        val selected = base.occurrencesIn(boundary, boundary).single()
        val twice = selected.copy(recurrence = RecurrenceRule(RecurrenceUnit.Days, 2))
        assertEquals(listOf(1, 3, 5, 7, 9, 11), base.withSeriesEdit(boundary, twice, EditScope.WholeSeries)
            .occurrencesIn(first, first.plusDays(10)).map { it.date.dayOfMonth })
        assertEquals(listOf(1, 2, 3, 5, 7, 9, 11), base.withSeriesEdit(boundary, twice, EditScope.ThisAndFuture)
            .occurrencesIn(first, first.plusDays(10)).map { it.date.dayOfMonth })
    }

    @Test fun structuralResetClearsOnlyAffectedExceptionsAndRestoresCancelledPositions() {
        val first = LocalDate.of(2027, 6, 1)
        val original = CalendarEvent(id = 7, title = "Course", date = first, time = LocalTime.of(9, 0),
            recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val second = original.occurrencesIn(first.plusDays(1), first.plusDays(1)).single()
        val third = original.occurrencesIn(first.plusDays(2), first.plusDays(2)).single()
        val customized = original.withOccurrenceEdit(first.plusDays(1), second.copy(title = "Custom"))
            .withOccurrenceEdit(first.plusDays(2), third.copy(time = LocalTime.of(11, 0), endTime = LocalTime.NOON))
            .copy(cancelledDates = setOf(first.plusDays(3)))
        val selected = customized.occurrencesIn(first.plusDays(2), first.plusDays(2)).single()
        val edited = selected.copy(time = LocalTime.of(10, 0), endTime = LocalTime.of(11, 0))
        val future = customized.withSeriesEdit(first.plusDays(2), edited, EditScope.ThisAndFuture)
        assertEquals(setOf(first.plusDays(1)), future.occurrenceEdits.keys)
        assertTrue(future.cancelledDates.isEmpty())
        assertEquals(listOf(9, 9, 10, 10, 10, 10),
            future.occurrencesIn(first, first.plusDays(5)).map { it.time?.hour })
        assertEquals("Custom", future.occurrencesIn(first.plusDays(1), first.plusDays(1)).single().title)
        val whole = customized.withSeriesEdit(first.plusDays(2), edited, EditScope.WholeSeries)
        assertTrue(whole.occurrenceEdits.isEmpty())
        assertTrue(whole.cancelledDates.isEmpty())
        assertEquals(List(6) { 10 }, whole.occurrencesIn(first, first.plusDays(5)).map { it.time?.hour })
    }

    @Test fun editingTheInheritedSeriesEndResetsAnOverrideThatAlreadyHadThatEnd() {
        val first = LocalDate.of(2027, 6, 1)
        val nominal = first.plusDays(2)
        val original = CalendarEvent(id = 7, title = "Course", date = first, time = LocalTime.of(9, 0),
            recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val third = original.occurrencesIn(nominal, nominal).single()
        val customized = original.withOccurrenceEdit(nominal,
            third.copy(time = LocalTime.of(11, 0), endTime = LocalTime.NOON))
        val inherited = requireNotNull(customized.inheritedOccurrence(nominal))
        assertEquals(LocalTime.of(9, 0), inherited.time)
        assertEquals(LocalTime.of(10, 0), inherited.endTime)
        val updated = customized.withSeriesEdit(nominal, inherited.copy(endTime = LocalTime.NOON), EditScope.WholeSeries)
        assertTrue(updated.occurrenceEdits.isEmpty())
        assertEquals(LocalTime.of(9, 0), updated.time)
        assertEquals(LocalTime.NOON, updated.endTime)
    }

    @Test fun oneOccurrenceCanKeepItsChosenElapsedDurationInAnotherDisplayZone() {
        val first = LocalDate.of(2027, 6, 1)
        val original = CalendarEvent(id = 19, title = "Course", date = first, time = LocalTime.of(9, 0),
            originZone = "Europe/Paris", elapsedMinutes = 60,
            recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val date = first.plusDays(2)
        val chosen = requireNotNull(validateEvent("Course", date.toString(), false, "09:00",
            zone = "Europe/Paris", endDateInput = date.toString(), endTimeInput = "11:00"))
        val edited = original.withOccurrenceEdit(date, chosen)
        val occurrence = edited.occurrencesIn(date, date).single()
        assertEquals(120L, occurrence.elapsedMinutes)
        assertEquals(LocalTime.of(7, 0), occurrence.inDisplayZone(java.time.ZoneId.of("UTC")).time)
        assertEquals(LocalTime.of(9, 0), occurrence.inDisplayZone(java.time.ZoneId.of("UTC")).endTime)
    }

    @Test fun legacyFiniteCountStillConsumesPastPositionsDuringAFutureRuleEdit() {
        val first = LocalDate.of(2027, 6, 1)
        val legacy = CalendarEvent(id = 41, title = "Legacy", date = first,
            time = LocalTime.of(9, 0), recurrence = RecurrenceRule(RecurrenceUnit.Days, 1, count = 5))
        val third = legacy.occurrencesIn(first.plusDays(2), first.plusDays(2)).single()
        val changed = legacy.withSeriesEdit(first.plusDays(2),
            third.copy(recurrence = RecurrenceRule(RecurrenceUnit.Days, 2, count = 5)), EditScope.ThisAndFuture)
        assertEquals(listOf(1, 2, 3, 5, 7), changed.occurrencesIn(first, first.plusDays(10))
            .map { it.date.dayOfMonth })
        assertEquals(3, changed.futureRevisions.single().template.recurrence?.count)
    }

    @Test fun textOverridesInheritOtherFieldsAndCancellationStaysNominal() {
        val first = LocalDate.of(2027, 6, 1)
        val original = CalendarEvent(id = 7, title = "Course", description = "Base", date = first,
            time = LocalTime.of(9, 0), recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val second = original.occurrencesIn(first.plusDays(1), first.plusDays(1)).single()
        val customized = original.withOccurrenceEdit(first.plusDays(1),
            second.copy(title = "Custom", description = "Local"))
            .copy(cancelledDates = setOf(first.plusDays(3)))
        val renamed = customized.copy(title = "Renamed", description = "Shared")
        val visible = renamed.occurrencesIn(first, first.plusDays(6))
        assertEquals(listOf("Renamed", "Custom", "Renamed", "Renamed", "Renamed", "Renamed"),
            visible.map { it.title })
        assertEquals(listOf("Shared", "Local", "Shared", "Shared", "Shared", "Shared"),
            visible.map { it.description })
        assertEquals(listOf(1, 2, 3, 5, 6, 7), visible.map { it.date.dayOfMonth })
    }
}
