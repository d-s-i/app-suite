package app.local.calendar

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class CalendarBackupTest {
    private val date = LocalDate.of(2028, 2, 15)
    private val dentist = CalendarEvent(8, "Dentist", "Checkup 🎉".repeat(20000), date, LocalTime.of(9, 0), "Europe/Paris", elapsedMinutes = 60)
    private val template = CalendarEvent(16, "Course", date = date, recurrence = RecurrenceRule(RecurrenceUnit.Days, 1, count = 10))
    private val series = template.copy(
        cancelledDates = setOf(date.plusDays(2)),
        occurrenceEdits = mapOf(date.plusDays(1) to OccurrenceEdit(title = "Custom")),
        futureRevisions = listOf(SeriesRevision(date.plusDays(3), template.copy(date = date.plusDays(3), endDate = date.plusDays(3),
            recurrence = RecurrenceRule(RecurrenceUnit.Months, 2, monthTarget = MonthlyTarget(dayOfMonth = 18)))))
    )
    private fun encode(events: List<CalendarEvent>) = ByteArrayOutputStream().also { CalendarBackup.write(it, events) }.toByteArray()
    private fun read(bytes: ByteArray) = CalendarBackup.read(ByteArrayInputStream(bytes))

    @Test fun roundTripsReminderChoicesOnOneEventAndOnTheSeriesRoot() {
        val reminders = setOf(ReminderDelay.OneHour, ReminderDelay.OneDay)
        val events = listOf(dentist.copy(reminders = reminders), series.copy(reminders = reminders))
        assertEquals(events, read(encode(events)))
        assertEquals(reminders, events.last().inheritedOccurrence(date.plusDays(3))!!.reminders)
    }

    @Test fun preservesCompleteRecordsAndEmptyBackups() {
        assertEquals(listOf(dentist, series), read(encode(listOf(dentist, series))))
        assertEquals(emptyList<CalendarEvent>(), read(encode(emptyList())))
    }

    @Test fun rejectsInvalidTimedEventsOverridesAndRevisions() {
        val reversed = dentist.copy(elapsedMinutes = null, endTime = LocalTime.of(8, 0))
        val invalidRevision = SeriesRevision(date.plusDays(3), dentist.copy(id = series.id,
            date = date.plusDays(3), endDate = date.plusDays(3), elapsedMinutes = Long.MAX_VALUE))
        val invalidOverride = OccurrenceEdit(date = date.plusDays(1), time = LocalTime.NOON,
            endDate = date, endTime = LocalTime.NOON, elapsedMinutes = 60)
        for (invalid in listOf(reversed, dentist.copy(elapsedMinutes = Long.MAX_VALUE),
            dentist.copy(endDate = LocalDate.MAX),
            series.copy(futureRevisions = listOf(invalidRevision)),
            series.copy(occurrenceEdits = mapOf(date.plusDays(1) to invalidOverride)))) {
            assertTrue("Invalid timing for ${invalid.title}", runCatching { read(encode(listOf(invalid))) }.isFailure)
        }
    }

    @Test fun preservesFoldGapAndLegacyTimingWithoutNormalizingStoredRecords() {
        val foldDay = LocalDate.of(2028, 10, 29)
        val fold = dentist.copy(date = foldDay, endDate = foldDay, time = LocalTime.of(2, 45),
            endTime = LocalTime.of(2, 15), elapsedMinutes = 30)
        val springDay = LocalDate.of(2028, 3, 26)
        val gap = dentist.copy(id = 9, date = springDay, endDate = springDay, time = LocalTime.of(2, 30),
            endTime = LocalTime.of(4, 30), elapsedMinutes = 60)
        val legacy = dentist.copy(id = 10, elapsedMinutes = null)
        val valid = listOf(fold, gap, legacy)
        assertEquals(valid, read(encode(valid)))
    }

    @Test fun preservesFirstSavedIdentityButRejectsUnsavedIdentity() {
        val saved = dentist.copy(id = 1, description = "")
        assertEquals(listOf(saved), read(encode(listOf(saved))))
        assertThrows(IllegalArgumentException::class.java) { read(encode(listOf(saved.copy(id = 0)))) }
    }

    @Test fun requiresAtLeastOneProjectedMinuteForLegacyRecords() {
        val start = LocalTime.of(9, 0)
        val legacy = dentist.copy(description = "", time = start, endTime = start.plusMinutes(1), elapsedMinutes = null)
        assertEquals(listOf(legacy), read(encode(listOf(legacy))))
        val tooShort = legacy.copy(endTime = start.plusSeconds(59))
        assertThrows(IllegalArgumentException::class.java) { read(encode(listOf(tooShort))) }
    }

    @Test fun rejectsInvalidHeaderVersionTruncationAndTrailingData() {
        val valid = encode(listOf(series))
        val unsupported = valid.copyOf().apply { this[7] = 3 }
        for (invalid in listOf("plain text".toByteArray(), unsupported, valid.copyOf(valid.size - 1), valid + 1.toByte())) {
            assertTrue(runCatching { read(invalid) }.isFailure)
        }
    }

    @Test fun rejectsInvalidRecordsAndRepeatedIdentities() {
        for (events in listOf(listOf(series, series), listOf(dentist.copy(originZone = "wrong")),
            listOf(dentist.copy(endTime = null)), listOf(series.copy(recurrence = null)))) {
            assertTrue(runCatching { read(encode(events)) }.isFailure)
        }
    }
}
