package app.local.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.ZoneId
import java.time.YearMonth

/** Calendar's app-local data/session boundary; storage errors do not erase private rows. */
internal class CalendarSession(private val store: CalendarEventStore) {
    private val actions = CalendarEventActions(store)
    var events by mutableStateOf<List<CalendarEvent>>(emptyList())
        private set
    var storageError by mutableStateOf(false)
        private set
    var loaded by mutableStateOf(false)
        private set

    val canDisplayEvents get() = loaded && !storageError

    fun load() {
        try { events = store.all() } catch (_: Exception) { storageError = true }
        finally { loaded = true }
    }

    fun beginCreation(screen: CalendarScreenState) {
        if (canDisplayEvents) screen.creating = true
    }

    fun needsReset(screen: CalendarScreenState, edited: CalendarEvent): Boolean =
        seriesResetRequired(events.singleOrNull { it.id == screen.editingEvent?.id },
            screen.editingEvent, edited, screen.editingScope)

    fun save(event: CalendarEvent, screen: CalendarScreenState, displayZone: ZoneId, confirmedReset: Boolean): Boolean = try {
        val original = screen.editingEvent
        val saved = actions.save(event, original, screen.editingScope, confirmedReset)
        if (saved != null) {
            events = saved
            screen.selected = (if (original == null) event.copy(date = event.firstOccurrenceDate()) else event)
                .inDisplayZone(displayZone).date
            screen.month = YearMonth.from(screen.selected)
            screen.cancelEditor()
        }
        saved != null
    } catch (_: Exception) { false }

    fun delete(event: CalendarEvent, scope: DeleteScope, screen: CalendarScreenState): Boolean = try {
        val remaining = actions.delete(event, scope, events)
        if (remaining != null) { events = remaining; screen.details = null }
        remaining != null
    } catch (_: Exception) { false }
}
