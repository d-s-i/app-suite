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
        override fun all(): List<CalendarEvent> {
            if (failLoad) throw IllegalStateException("read failed")
            return events
        }
        override fun save(event: CalendarEvent): Long { events = listOf(event.copy(id = 17)); return 17 }
        override fun editOccurrence(id: Long, nominal: LocalDate, edited: CalendarEvent): Boolean = false
        override fun editSeries(id: Long, nominal: LocalDate, edited: CalendarEvent,
            scope: EditScope, confirmReset: Boolean): Boolean = false
        override fun delete(id: Long): Boolean { events = events.filterNot { it.id == id }; return true }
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
