package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class CalendarEventActionsTest {
    private val first = LocalDate.of(2027, 1, 15)
    private val oneTime = requireNotNull(validateEvent("Dentist", first.toString(), false, "09:00", zone = "Europe/Paris"))

    private class Store : CalendarEventStore {
        var events = emptyList<CalendarEvent>()
        var calls = emptyList<String>()
        var failRead = false
        var rejectCancel = false
        override fun all(): List<CalendarEvent> {
            if (failRead) throw IllegalStateException("read failure")
            return events
        }
        override fun save(event: CalendarEvent): Long {
            calls += "save"
            events = listOf(event.copy(id = 17))
            return 17
        }
        override fun editOccurrence(id: Long, nominal: LocalDate, edited: CalendarEvent): Boolean {
            calls += "occurrence:$id:$nominal"
            events = listOf(edited.copy(id = id))
            return true
        }
        override fun editSeries(id: Long, nominal: LocalDate, edited: CalendarEvent,
            scope: EditScope, confirmReset: Boolean): Boolean {
            calls += "series:$id:$nominal:$scope:$confirmReset"
            events = listOf(edited.copy(id = id))
            return true
        }
        override fun delete(id: Long): Boolean {
            calls += "delete:$id"
            events = events.filterNot { it.id == id }
            return true
        }
        override fun cancelOccurrence(id: Long, date: LocalDate): Boolean {
            calls += "cancel:$id:$date"
            return !rejectCancel
        }
    }

    @Test fun saveRefreshesWithoutChangingTheStoredZoneOrSilencingReadErrors() {
        val store = Store()
        val result = requireNotNull(CalendarEventActions(store).save(oneTime, null, null, false))
        assertEquals(listOf("save"), store.calls)
        assertEquals(first, result.single().date)
        assertEquals("Europe/Paris", result.single().originZone)
        store.failRead = true
        assertNull(CalendarEventActions(store).save(oneTime, null, null, false))
    }

    @Test fun scopedEditsUseTheNominalPositionAndOnlyRefreshAfterSuccess() {
        val store = Store()
        val series = CalendarEvent(id = 42, title = "Course", date = first, time = LocalTime.of(9, 0),
            recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val nominal = first.plusDays(2)
        val chosen = requireNotNull(series.inheritedOccurrence(nominal))
        val edited = chosen.copy(title = "Custom", date = nominal.plusDays(1))
        val actions = CalendarEventActions(store)
        assertNull(actions.save(edited, chosen, null, false))
        assertTrue(store.calls.isEmpty())
        val one = requireNotNull(actions.save(edited, chosen, EditScope.ThisOccurrence, false))
        assertEquals("occurrence:42:$nominal", store.calls.single())
        assertEquals(edited.date, one.single().date)
        val future = requireNotNull(actions.save(edited, chosen, EditScope.ThisAndFuture, true))
        assertEquals("series:42:$nominal:ThisAndFuture:true", store.calls.last())
        assertEquals(edited.date, future.single().date)
    }

    @Test fun wholeSeriesEditFallsBackToTheSeriesStartWhenNoNominalOverrideExists() {
        val store = Store()
        val series = CalendarEvent(id = 42, title = "Course", date = first,
            recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val edited = series.copy(title = "Renamed")
        assertEquals(listOf(edited), CalendarEventActions(store).save(edited, series, EditScope.WholeSeries, false))
        assertEquals("series:42:$first:WholeSeries:false", store.calls.single())
    }

    @Test fun deletionKeepsOtherEventsAndCancelsOnlyTheNominalPosition() {
        val store = Store()
        val series = CalendarEvent(id = 42, title = "Course", date = first,
            recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val neighbour = CalendarEvent(id = 43, title = "Dentist", date = first)
        store.events = listOf(series, neighbour)
        val actions = CalendarEventActions(store)
        val selected = requireNotNull(series.inheritedOccurrence(first.plusDays(2)))
        val afterCancel = requireNotNull(actions.delete(selected, DeleteScope.ThisOccurrence, store.events))
        assertEquals("cancel:42:${first.plusDays(2)}", store.calls.single())
        assertEquals(setOf(first.plusDays(2)), afterCancel.first().cancelledDates)
        assertEquals(neighbour, afterCancel.last())
        store.rejectCancel = true
        assertNull(actions.delete(selected, DeleteScope.ThisOccurrence, afterCancel))
        assertEquals(listOf(series, neighbour), store.events)
        store.rejectCancel = false
        val afterWhole = requireNotNull(actions.delete(series, DeleteScope.WholeSeries, afterCancel))
        assertEquals(listOf(neighbour), afterWhole)
        assertEquals("delete:42", store.calls.last())
        assertEquals(emptyList<CalendarEvent>(), actions.delete(neighbour, DeleteScope.ThisOccurrence, afterWhole))
        assertEquals("delete:43", store.calls.last())
    }

    @Test fun draftForEditKeepsOccurrenceOverridesWithoutChangingTheSavedSeries() {
        val series = CalendarEvent(id = 42, title = "Course", date = first, time = LocalTime.of(9, 0),
            recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        val nominal = first.plusDays(2)
        val selected = requireNotNull(series.inheritedOccurrence(nominal))
        val stored = series.withOccurrenceEdit(nominal, selected.copy(title = "Custom"))
        val open = stored.occurrencesIn(nominal, nominal).single()
        assertEquals("Custom", draftForEdit(open, EditScope.ThisOccurrence, listOf(stored)).title)
        assertEquals("Course", draftForEdit(open, EditScope.WholeSeries, listOf(stored)).title)
        assertEquals("Course", stored.title)
        val base = draftForEdit(series, EditScope.ThisOccurrence, listOf(series))
        assertEquals("Course", base.title)
        assertEquals(first, base.nominalDate)
        val missing = stored.copy(id = 987)
        assertEquals(open, draftForEdit(open, EditScope.WholeSeries, listOf(missing)))
        val finite = series.copy(recurrence = RecurrenceRule(RecurrenceUnit.Days, 1, count = 1))
        val outside = open.copy(date = first.plusDays(10), nominalDate = first.plusDays(10))
        assertEquals(outside, draftForEdit(outside, EditScope.ThisOccurrence, listOf(finite)))
    }
}
