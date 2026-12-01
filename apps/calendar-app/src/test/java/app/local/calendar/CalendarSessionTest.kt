package app.local.calendar

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class CalendarSessionTest {
    private val first = LocalDate.parse("2027-02-06")
    private class Store : CalendarEventStore {
        var events = emptyList<CalendarEvent>()
        var failLoad = false
        var failRefreshAfterSave = false
        var failDelete = false
        override fun <T> atomicSave(write: () -> T): T {
            val original = events
            return try { write() } catch (e: Exception) { events = original; throw e }
        }
        override fun all(): List<CalendarEvent> {
            if (failLoad) throw IllegalStateException("read failed")
            return events
        }
        override fun save(event: CalendarEvent): Long {
            events = listOf(event.copy(id = 17)); failLoad = failRefreshAfterSave; return 17
        }
        override fun editOccurrence(id: Long, nominal: LocalDate, edited: CalendarEvent): Boolean = false
        override fun editSeries(id: Long, nominal: LocalDate, edited: CalendarEvent,
            scope: EditScope, confirmReset: Boolean): Boolean = false
        override fun delete(id: Long): Boolean {
            if (failDelete) error("write failed")
            events = events.filterNot { it.id == id }; return true
        }
        override fun cancelOccurrence(id: Long, date: LocalDate): Boolean = false
    }

    @Test fun loadAndCreationPreserveTheStorageFailureGate() {
        val store = Store()
        val session = CalendarSession(store)
        val screen = CalendarScreenState(first)
        session.beginCreation(screen)
        assertFalse(screen.creating)
        session.load()
        assertTrue(session.loaded)
        session.beginCreation(screen)
        assertTrue(screen.creating)
        val broken = CalendarSession(Store().apply { failLoad = true })
        val otherScreen = CalendarScreenState(first)
        broken.load()
        assertTrue(broken.storageError)
        assertTrue(broken.loaded)
        broken.beginCreation(otherScreen)
        assertFalse(otherScreen.creating)
    }

    @Test fun failedRefreshRollsBackSaveAndFailedDeleteKeepsTheDetailsRetryable() {
        val original = CalendarEvent(id = 17, title = "Existing", description = "Original", date = first)
        val edited = original.copy(description = "Revised")
        val store = Store().apply { events = listOf(original) }
        val session = CalendarSession(store).also { it.load() }
        val screen = CalendarScreenState(first).apply { creating = true; editingEvent = original }
        val zone = ZoneId.of("UTC")
        store.failRefreshAfterSave = true
        assertFalse(session.save(edited, screen, zone, false))
        assertEquals(listOf(original), store.events)
        assertEquals(listOf(original), session.events)
        assertTrue(screen.creating)
        store.failRefreshAfterSave = false
        assertTrue(session.save(edited, screen, zone, false))
        assertEquals(listOf(edited), store.events)
        screen.details = edited
        store.failDelete = true
        assertFalse(session.delete(edited, DeleteScope.WholeSeries, screen))
        assertEquals(edited, screen.details)
        assertEquals(listOf(edited), store.events)
        store.failDelete = false
        assertTrue(session.delete(edited, DeleteScope.WholeSeries, screen))
        assertTrue(store.events.isEmpty())
    }

    @Test fun savingAndDeletingPreserveSelectedDateAndVisibleRows() {
        val store = Store()
        val session = CalendarSession(store)
        val screen = CalendarScreenState(first)
        val event = CalendarEvent(title = "Dentist", date = first)
        assertTrue(session.save(event, screen, ZoneId.of("UTC"), false))
        assertEquals(first, screen.selected)
        assertEquals(17, session.events.single().id)
        assertFalse(screen.creating)
        screen.details = session.events.single()
        assertTrue(session.delete(screen.details!!, DeleteScope.WholeSeries, screen))
        assertNull(screen.details)
        assertTrue(session.events.isEmpty())
    }
}
