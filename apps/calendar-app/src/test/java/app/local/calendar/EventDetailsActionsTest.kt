package app.local.calendar

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class EventDetailsActionsTest {
    private val first = LocalDate.parse("2027-02-06")

    @Test fun deletionRequiresAChosenRecurringScopeAndPreservesFailureMessages() {
        val event = CalendarEvent(title = "Dentist", date = first)
        val series = event.copy(recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        assertEquals(DeleteScope.WholeSeries, deleteScopeFor(event, null))
        assertNull(deleteScopeFor(series, null))
        assertEquals(DeleteScope.ThisOccurrence, deleteScopeFor(series, DeleteScope.ThisOccurrence))
        val errors = mutableListOf<String>()
        var calls = 0
        attemptDetailsDelete(series, null, onDelete = { _, _ -> calls++; true }, onError = errors::add)
        assertEquals("Choose which occurrence to delete", errors.single())
        assertEquals(0, calls)
        attemptDetailsDelete(series, DeleteScope.ThisOccurrence, onDelete = { _, scope ->
            calls++
            assertEquals(DeleteScope.ThisOccurrence, scope)
            false
        }, onError = errors::add)
        assertEquals("Could not delete event. Please retry.", errors.last())
        attemptDetailsDelete(event, null, onDelete = { _, scope ->
            calls++
            assertEquals(DeleteScope.WholeSeries, scope)
            true
        }, onError = errors::add)
        assertEquals(2, calls)
        assertEquals(2, errors.size)
    }

    @Test fun oneTimeEditOpensDirectlyButRecurringEditRequiresScope() {
        val event = CalendarEvent(title = "Dentist", date = first)
        val series = event.copy(recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val chosen = mutableListOf<EditScope>()
        var prompted = 0
        handleDetailsEdit(event, chosen::add) { prompted++ }
        assertEquals(listOf(EditScope.WholeSeries), chosen)
        assertEquals(0, prompted)
        handleDetailsEdit(series, chosen::add) { prompted++ }
        assertEquals(listOf(EditScope.WholeSeries), chosen)
        assertEquals(1, prompted)
    }
}
