package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class LocalEventPolicyTest {
    private val first = LocalDate.parse("2027-06-01")
    private val series = CalendarEvent(id = 42, title = "Course", date = first,
        time = LocalTime.of(9, 0), recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))

    @Test fun occurrenceChangeKeepsNominalIdentityAndRefusesRuleChangesOrMissingPositions() {
        val nominal = first.plusDays(2)
        val edited = requireNotNull(series.inheritedOccurrence(nominal)).copy(title = "Custom")
        assertEquals("Custom", occurrenceEditFor(series, nominal, edited)?.title)
        assertNull(occurrenceEditFor(series, nominal, edited.copy(recurrence = RecurrenceRule(RecurrenceUnit.Weeks, 1))))
        assertNull(occurrenceEditFor(series, first.minusDays(1), edited))
    }

    @Test fun cancellationTargetsARealNominalStartEvenWhenAnOverrideMovedIt() {
        val nominal = first.plusDays(2)
        assertTrue(canCancelOccurrence(series, nominal))
        assertFalse(canCancelOccurrence(series, first.minusDays(1)))
        assertFalse(canCancelOccurrence(series.copy(recurrence = null), nominal))
        val moved = series.withOccurrenceEdit(nominal,
            requireNotNull(series.inheritedOccurrence(nominal)).copy(date = first.plusDays(3)))
        assertTrue(canCancelOccurrence(moved, nominal))
    }

    @Test fun unchangedOverridesDoNotRequireResetButEachIndependentLossDoes() {
        val nominal = first.plusDays(2)
        val selected = requireNotNull(series.inheritedOccurrence(nominal))
        val editedOnly = series.withOccurrenceEdit(first.plusDays(1),
            requireNotNull(series.inheritedOccurrence(first.plusDays(1))).copy(title = "Custom"))
        val cancelledOnly = series.copy(cancelledDates = setOf(first.plusDays(3)))
        val renamed = selected.copy(title = "Renamed")
        assertNotNull(seriesEditFor(editedOnly, nominal, renamed, EditScope.WholeSeries, false))
        assertNotNull(seriesEditFor(cancelledOnly, nominal, renamed, EditScope.WholeSeries, false))
        val retimed = selected.copy(time = LocalTime.of(10, 0), endTime = LocalTime.of(11, 0))
        assertNull(seriesEditFor(editedOnly, nominal, retimed, EditScope.WholeSeries, false))
        assertNull(seriesEditFor(cancelledOnly, nominal, retimed, EditScope.WholeSeries, false))
        assertTrue(dropsExceptions(editedOnly,
            requireNotNull(seriesEditFor(editedOnly, nominal, retimed, EditScope.WholeSeries, true))))
        assertTrue(dropsExceptions(cancelledOnly,
            requireNotNull(seriesEditFor(cancelledOnly, nominal, retimed, EditScope.WholeSeries, true))))
    }

    @Test fun structuralSeriesResetNeedsConsentWithoutMutatingTheSource() {
        val nominal = first.plusDays(2)
        val selected = requireNotNull(series.inheritedOccurrence(nominal))
        val root = series.withOccurrenceEdit(first.plusDays(1),
            requireNotNull(series.inheritedOccurrence(first.plusDays(1))).copy(title = "Custom"))
            .copy(cancelledDates = setOf(first.plusDays(3)))
        val changed = selected.copy(time = LocalTime.of(10, 0), endTime = LocalTime.of(11, 0))
        assertNull(seriesEditFor(root, nominal, changed, EditScope.WholeSeries, confirmReset = false))
        val approved = requireNotNull(seriesEditFor(root, nominal, changed, EditScope.WholeSeries, confirmReset = true))
        assertTrue(dropsExceptions(root, approved))
        assertEquals(setOf(first.plusDays(3)), root.cancelledDates)
        assertNotNull(seriesEditFor(series, nominal, selected.copy(title = "Renamed"), EditScope.WholeSeries, false))
    }
}
