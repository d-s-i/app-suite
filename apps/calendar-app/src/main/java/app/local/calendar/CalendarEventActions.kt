package app.local.calendar

import java.time.LocalDate

/** Calendar-owned operations needed by screen policy; SQLite stays at the implementation edge. */
internal interface CalendarEventStore {
    fun <T> atomicSave(write: () -> T): T = write()
    fun all(): List<CalendarEvent>
    fun save(event: CalendarEvent): Long
    fun editOccurrence(id: Long, nominal: LocalDate, edited: CalendarEvent): Boolean
    fun editSeries(id: Long, nominal: LocalDate, edited: CalendarEvent, scope: EditScope,
        confirmReset: Boolean): Boolean
    fun delete(id: Long): Boolean
    fun cancelOccurrence(id: Long, date: LocalDate): Boolean
}

internal class SqliteCalendarEventStore(private val store: LocalEvents) : CalendarEventStore {
    override fun <T> atomicSave(write: () -> T): T = store.atomicSave(write)
    override fun all(): List<CalendarEvent> = store.all()
    override fun save(event: CalendarEvent): Long = store.save(event)
    override fun editOccurrence(id: Long, nominal: LocalDate, edited: CalendarEvent): Boolean =
        store.editOccurrence(id, nominal, edited)
    override fun editSeries(id: Long, nominal: LocalDate, edited: CalendarEvent, scope: EditScope,
        confirmReset: Boolean): Boolean = store.editSeries(id, nominal, edited, scope, confirmReset)
    override fun delete(id: Long): Boolean = store.delete(id)
    override fun cancelOccurrence(id: Long, date: LocalDate): Boolean = store.cancelOccurrence(id, date)
}

/** Does not own Compose state; a failed write/read leaves the screen unchanged. */
internal class CalendarEventActions(private val store: CalendarEventStore) {
    private fun writeRecurring(event: CalendarEvent, original: CalendarEvent, scope: EditScope?,
        confirmedReset: Boolean): Boolean {
        val nominal = original.nominalDate ?: original.date
        return when (scope) {
            EditScope.ThisOccurrence -> store.editOccurrence(original.id, nominal, event)
            EditScope.WholeSeries, EditScope.ThisAndFuture ->
                store.editSeries(original.id, nominal, event, requireNotNull(scope), confirmedReset)
            null -> false
        }
    }

    private fun write(event: CalendarEvent, original: CalendarEvent?, scope: EditScope?,
        confirmedReset: Boolean): Boolean = if (original?.recurrence != null)
        writeRecurring(event, original, scope, confirmedReset)
    else { store.save(event); true }

    fun save(event: CalendarEvent, original: CalendarEvent?, scope: EditScope?,
        confirmedReset: Boolean): List<CalendarEvent>? = try {
        store.atomicSave { if (write(event, original, scope, confirmedReset)) store.all() else null }
    } catch (_: Exception) { null }

    fun delete(event: CalendarEvent, scope: DeleteScope, events: List<CalendarEvent>): List<CalendarEvent>? = try {
        val whole = deletesWholeEvent(event, scope)
        val nominal = event.nominalDate ?: event.date
        val deleted = if (whole) store.delete(event.id) else store.cancelOccurrence(event.id, nominal)
        if (!deleted) null else eventsAfterDeletion(events, event, whole, nominal)
    } catch (_: Exception) { null }
}

private fun deletesWholeEvent(event: CalendarEvent, scope: DeleteScope): Boolean =
    event.recurrence == null || scope == DeleteScope.WholeSeries

private fun eventsAfterDeletion(events: List<CalendarEvent>, event: CalendarEvent, whole: Boolean,
    nominal: LocalDate): List<CalendarEvent> = if (whole) events.filterNot { it.id == event.id }
else events.map { if (it.id == event.id) it.copy(cancelledDates = it.cancelledDates + nominal) else it }

/** A nominal position is the edit identity even when an occurrence was moved. */
internal fun draftForEdit(chosen: CalendarEvent, scope: EditScope, events: List<CalendarEvent>): CalendarEvent {
    val stored = events.singleOrNull { it.id == chosen.id }
    return if (chosen.recurrence != null && stored != null) inheritedEditDraft(chosen, stored, scope)
        else stored ?: chosen
}

private fun inheritedEditDraft(chosen: CalendarEvent, stored: CalendarEvent, scope: EditScope): CalendarEvent {
    val nominal = chosen.nominalDate ?: stored.date
    val inherited = stored.inheritedOccurrence(nominal) ?: return chosen
    return if (scope == EditScope.ThisOccurrence)
        stored.occurrenceEdits[nominal]?.applyTo(inherited) ?: inherited
    else inherited
}
