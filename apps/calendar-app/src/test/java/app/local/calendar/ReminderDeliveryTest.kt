package app.local.calendar

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.*
import org.junit.Test

class ReminderDeliveryTest {
    private val date = LocalDate.parse("2028-04-15")
    private val event = CalendarEvent(id = 7, title = "Dentist", date = date, time = LocalTime.NOON)

    @Test fun persistedMaskDoesNotAddAnHourReminder() {
        assertEquals(0, emptySet<ReminderDelay>().reminderMask())
        val selected = setOf(ReminderDelay.FourHours, ReminderDelay.OneWeek)
        assertEquals(0x12, selected.reminderMask())
        assertEquals(selected, remindersFromMask(0x12))
        assertEquals(emptySet<ReminderDelay>(), remindersFromMask(0))
        assertThrows(IllegalArgumentException::class.java) { remindersFromMask(0x80) }
    }

    @Test fun refreshRetainsAnAlreadyRegisteredAlarmExactlyAtItsTarget() {
        val now = Instant.parse("2028-04-15T11:00:00Z")
        val next = now.plusSeconds(60)
        assertEquals(setOf(now, next), retainedReminderTargets(setOf(now), setOf(next), now))
        assertEquals(setOf(next), retainedReminderTargets(emptySet(), setOf(next), now))
    }

    @Test fun refreshRequiresLoadedLocalStorageAndKnownAccess() {
        assertFalse(reminderRefreshEnabled(false, true, ReminderAccess.Ready))
        assertFalse(reminderRefreshEnabled(true, false, ReminderAccess.Ready))
        assertFalse(reminderRefreshEnabled(true, true, null))
        ReminderAccess.entries.forEach { assertTrue(reminderRefreshEnabled(true, true, it)) }
    }

    @Test fun queueReservesRoomForDeferredAlarmsAndRefreshesRecurringEvents() {
        val now = Instant.parse("2028-04-15T08:00:00Z")
        val existing = now.minusSeconds(1)
        val timed = event.copy(reminders = setOf(ReminderDelay.OneHour))
        val upcoming = now.plusSeconds(3 * 3600)
        // L'ancre du midi est toujours présente + le rappel d'avance.
        val anchor = Instant.parse("2028-04-15T12:00:00Z")
        assertEquals(setOf(existing, upcoming, anchor), desiredReminderTargets(listOf(timed), setOf(existing), now, ZoneOffset.UTC))
        val recurring = timed.copy(recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
        assertTrue(now.plusSeconds(30 * 86400) in desiredReminderTargets(listOf(recurring), emptySet(), now, ZoneOffset.UTC))
        val full = (1L..256).map { now.minusSeconds(it) }.toSet()
        assertEquals(full, desiredReminderTargets(listOf(timed), full, now, ZoneOffset.UTC))
    }

    @Test fun dueAlarmMustBePositivePersistedAndNotEarly() {
        val now = Instant.parse("2028-04-15T11:00:00Z")
        assertTrue(isScheduledReminderDue(now, now, setOf(now)))
        assertFalse(isScheduledReminderDue(now, now.minusMillis(1), setOf(now)))
        assertFalse(isScheduledReminderDue(now, now, emptySet()))
        assertFalse(isScheduledReminderDue(Instant.EPOCH, now, setOf(Instant.EPOCH)))
        val timed = event.copy(reminders = setOf(ReminderDelay.OneHour))
        assertEquals(listOf(timed), remindersDueAt(listOf(timed), now, ZoneOffset.UTC))
        assertTrue(remindersDueAt(listOf(timed), now.minusSeconds(1), ZoneOffset.UTC).isEmpty())
    }

    @Test fun allSevenDelaysChooseTheExpectedInstant() {
        val expected = listOf("04-15T11:00", "04-15T08:00", "04-14T12:00", "04-12T12:00",
            "04-08T12:00", "04-01T12:00", "03-16T12:00")
        ReminderDelay.entries.zip(expected).forEach { (delay, target) ->
            val next = nextReminderBatch(listOf(event.copy(reminders = setOf(delay))), Instant.EPOCH, ZoneOffset.UTC)
            assertEquals(Instant.parse("2028-${target}:00Z"), next?.target)
            assertEquals(listOf(7L), next?.events?.map { it.id })
        }
    }

    @Test fun delayedFirstAlarmDoesNotDiscardOtherScheduledTargetsOrCreateCatchup() {
        val first = Instant.parse("2028-04-15T08:00:00Z")
        val second = Instant.parse("2028-04-15T11:00:00Z")
        val anchor = Instant.parse("2028-04-15T12:00:00Z")
        val now = second.plusSeconds(90)
        val eventWithTwoReminders = event.copy(reminders = setOf(ReminderDelay.FourHours, ReminderDelay.OneHour))
        assertEquals(setOf(first, second, anchor), reminderBatches(listOf(eventWithTwoReminders), first, ZoneOffset.UTC).keys)
        val future = reminderBatches(listOf(eventWithTwoReminders), now, ZoneOffset.UTC).keys
        assertEquals(setOf(anchor), future)
        assertEquals(setOf(second, anchor), retainedReminderTargets(setOf(second, anchor), future, now))
        assertEquals(setOf(anchor), retainedReminderTargets(emptySet(), future, now))
    }

    @Test fun springTimeChangeSubtracts24ElapsedHoursFromTheTimedStart() {
        val paris = ZoneId.of("Europe/Paris")
        val spring = event.copy(date = LocalDate.parse("2028-03-26"), originZone = paris.id,
            reminders = setOf(ReminderDelay.OneDay))
        val anchor = Instant.parse("2028-03-26T10:00:00Z")
        val target = Instant.parse("2028-03-25T10:00:00Z")
        assertEquals(setOf(target, anchor), reminderBatches(listOf(spring), Instant.EPOCH, paris).keys)
        assertEquals(setOf(target, anchor), reminderBatches(listOf(spring), Instant.EPOCH, ZoneOffset.UTC).keys)
    }

    @Test fun allDayAnchorUsesFirstDayInTheCurrentZone() {
        val trip = event.copy(time = null, endTime = null, endDate = date.plusDays(1),
            reminders = setOf(ReminderDelay.OneHour))
        val utcAnchor = Instant.parse("2028-04-15T09:00:00Z")
        val parisAnchor = Instant.parse("2028-04-15T09:00:00+02:00")
        assertEquals(setOf(Instant.parse("2028-04-15T08:00:00Z"), utcAnchor),
            reminderBatches(listOf(trip), Instant.EPOCH, ZoneOffset.UTC).keys)
        assertEquals(setOf(Instant.parse("2028-04-15T06:00:00Z"), parisAnchor),
            reminderBatches(listOf(trip), Instant.EPOCH, ZoneId.of("Europe/Paris")).keys)
    }

    @Test fun reschedulingUsesOnlyTheRemainingOccurrenceStarts() {
        val series = event.copy(recurrence = RecurrenceRule(RecurrenceUnit.Days, 1, count = 3),
            reminders = setOf(ReminderDelay.OneHour))
        val moved = series.withOccurrenceEdit(date, event.copy(time = LocalTime.of(12, 10), endTime = LocalTime.of(13, 10)))
            .copy(cancelledDates = setOf(date.plusDays(1)))
        val from = Instant.parse("2028-04-15T10:00:00Z")
        val batches = reminderBatches(listOf(moved), from, ZoneOffset.UTC)
        // Chaque occurrence encore active donne son ancre midi + le rappel 1 h décalé.
        assertEquals(setOf(
            Instant.parse("2028-04-15T11:10:00Z"),
            Instant.parse("2028-04-15T12:10:00Z"),
            Instant.parse("2028-04-17T11:00:00Z"),
            Instant.parse("2028-04-17T12:00:00Z"),
        ), batches.keys)
        val sansRappels = moved.copy(reminders = emptySet())
        // Même sans rappels, l'ancre est toujours présente.
        assertEquals(setOf(Instant.parse("2028-04-15T12:10:00Z"), Instant.parse("2028-04-17T12:00:00Z")),
            reminderBatches(listOf(sansRappels), from, ZoneOffset.UTC).keys)
    }

    @Test fun futureSchedulingSkipsElapsedTargetsAndGroupsSimultaneousEvents() {
        val same = event.copy(id = 8, reminders = setOf(ReminderDelay.OneHour))
        val now = Instant.parse("2028-04-15T10:00:00Z")
        val batch = nextReminderBatch(listOf(event.copy(reminders = setOf(ReminderDelay.FourHours, ReminderDelay.OneHour)), same), now, ZoneOffset.UTC)!!
        // Le rappel 4 h (08:00) est déjà passé ; l'ancre midi est aussi dans le lot ; le plus proche est 11:00.
        assertEquals(Instant.parse("2028-04-15T11:00:00Z"), batch.target)
        assertEquals(listOf(7L,8L), batch.events.map { it.id })
        val completed = Instant.parse("2028-04-15T12:00:00Z").plusSeconds(1)
        assertNull(nextReminderBatch(listOf(same), completed, ZoneOffset.UTC))
    }
}
