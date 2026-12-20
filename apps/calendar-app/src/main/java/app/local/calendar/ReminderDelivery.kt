package app.local.calendar

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

internal data class ReminderBatch(val target: Instant, val events: List<CalendarEvent>)

private val ReminderDelay.hours: Long get() = when (this) {
    ReminderDelay.OneHour -> 1
    ReminderDelay.FourHours -> 4
    ReminderDelay.OneDay -> 24
    ReminderDelay.ThreeDays -> 72
    ReminderDelay.OneWeek -> 168
    ReminderDelay.TwoWeeks -> 336
    ReminderDelay.OneMonth -> 720
}

internal fun reminderBatches(events: List<CalendarEvent>, from: Instant, zone: ZoneId): Map<Instant, List<CalendarEvent>> {
    val batches = sortedMapOf<Instant, MutableList<CalendarEvent>>()
    // Search a bounded recurrence window; wake again before it expires if empty.
    val start = from.atZone(zone).toLocalDate().minusDays(2)
    val end = start.plusDays(64)
    for (event in events) {
        val occurrences = if (event.recurrence == null) listOf(event) else event.occurrencesIn(start, end)
        occurrences.forEach { occurrence ->
            addOccurrenceReminders(batches, occurrence, event.reminders, from, zone)
        }
    }
    return batches.mapValues { (_, events) -> events.distinctBy { it.id to it.nominalDate } }
}

private fun addOccurrenceReminders(batches: MutableMap<Instant, MutableList<CalendarEvent>>,
    occurrence: CalendarEvent, delays: Set<ReminderDelay>, from: Instant, zone: ZoneId) {
    val anchor = reminderAnchor(occurrence, zone)
    // Toujours une notification à l'heure de l'événement, même sans rappel coché.
    if (anchor >= from) batches.getOrPut(anchor) { mutableListOf() }.add(occurrence)
    for (delay in delays) {
        val target = anchor.minus(delay.hours, ChronoUnit.HOURS)
        if (target >= from) batches.getOrPut(target) { mutableListOf() }.add(occurrence)
    }
}

private fun reminderAnchor(event: CalendarEvent, zone: ZoneId): Instant =
    if (event.time == null) event.date.atTime(9, 0).atZone(zone).toInstant()
    else event.date.atTime(event.time).atZone(ZoneId.of(event.originZone)).toInstant()

internal fun nextReminderBatch(events: List<CalendarEvent>, from: Instant, zone: ZoneId): ReminderBatch? =
    reminderBatches(events, from, zone).entries.firstOrNull()?.let { ReminderBatch(it.key, it.value) }

internal fun desiredReminderTargets(events: List<CalendarEvent>, deferred: Set<Instant>, from: Instant, zone: ZoneId): Set<Instant> {
    val batches = reminderBatches(events, from, zone).keys
    val horizon = from.plus(30, ChronoUnit.DAYS)
    val future = if (events.any(::hasRecurringReminders)) batches.filter { it < horizon } + horizon else batches
    // Reserve headroom below Android's per-app alarm limit. Each callback refills the queue.
    return retainedReminderTargets(deferred, future.sorted().take((256 - deferred.size).coerceAtLeast(0)).toSet(), from)
}

private fun hasRecurringReminders(event: CalendarEvent) = event.recurrence != null && event.reminders.isNotEmpty()

internal fun isScheduledReminderDue(target: Instant, now: Instant, scheduled: Set<Instant>): Boolean =
    target > Instant.EPOCH && target <= now && target in scheduled

internal fun remindersDueAt(events: List<CalendarEvent>, target: Instant, zone: ZoneId): List<CalendarEvent> =
    reminderBatches(events, target, zone)[target].orEmpty()

/** An overdue target is eligible only if it was already scheduled with Android. */
internal fun retainedReminderTargets(scheduled: Set<Instant>, future: Set<Instant>, now: Instant): Set<Instant> =
    scheduled.filter { it <= now }.toSet() + future
