package app.local.calendar

import androidx.test.platform.app.InstrumentationRegistry
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class LocalEventsTest {
    @Test fun existingV1DataGetsItsPreviouslyDerivedEndWithoutLosingIdentity() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "migration-${System.nanoTime()}.db"
        try {
            SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).also { it.parentFile?.mkdirs() }, null).use { old ->
                old.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, event_date TEXT NOT NULL, event_time TEXT, origin_zone TEXT NOT NULL)")
                old.insertOrThrow("events", null, ContentValues().apply {
                    put("id", 27L); put("title", "Dentist"); put("description", "Checkup"); put("event_date", "2027-02-06"); put("event_time", "23:30"); put("origin_zone", "UTC")
                })
                old.insertOrThrow("events", null, ContentValues().apply {
                    put("id", 28L); put("title", "Picnic"); put("description", "Outside"); put("event_date", "2027-02-06"); putNull("event_time"); put("origin_zone", "UTC")
                })
                old.version = 1
            }
            LocalEvents(context, name).use { store ->
                val rows = store.all()
                assertEquals(2, rows.size)
                val timed = rows.single { it.id == 27L }
                val allDay = rows.single { it.id == 28L }
                assertEquals("Dentist", timed.title)
                assertEquals("Checkup", timed.description)
                assertEquals(LocalDate.parse("2027-02-07"), timed.endDate)
                assertEquals(LocalTime.of(0, 30), timed.endTime)
                assertEquals("Picnic", allDay.title)
                assertEquals("Outside", allDay.description)
                assertEquals(LocalDate.parse("2027-02-06"), allDay.endDate)
                assertNull(allDay.endTime)
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun existingV2RowsUpgradeWithoutChangingIdentityOrEnd() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "v2-recurrence-${System.nanoTime()}.db"
        try {
            SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).also { it.parentFile?.mkdirs() }, null).use { v2 ->
                v2.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, event_date TEXT NOT NULL, event_time TEXT, origin_zone TEXT NOT NULL, end_date TEXT NOT NULL, end_time TEXT)")
                v2.insertOrThrow("events", null, ContentValues().apply {
                    put("id", 91L); put("title", "Night"); put("description", "old value")
                    put("event_date", "2027-02-06"); put("event_time", "23:30"); put("origin_zone", "UTC")
                    put("end_date", "2027-02-07"); put("end_time", "01:15")
                })
                v2.version = 2
            }
            LocalEvents(context, name).use { store ->
                val saved = store.all().single()
                assertEquals(91L, saved.id)
                assertEquals("old value", saved.description)
                assertEquals(LocalDate.parse("2027-02-07"), saved.endDate)
                assertEquals(LocalTime.of(1, 15), saved.endTime)
                assertNull(saved.recurrence)
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun recurrenceRuleSurvivesClosingAndReopeningPrivateStore() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "repeat-${System.nanoTime()}.db"
        val date = LocalDate.of(2027, 1, 30)
        val rule = requireNotNull(validateRecurrence("days", "3", "count", "3", date))
        try {
            LocalEvents(context, name).use { store ->
                store.save(CalendarEvent(title = "Course", date = date, time = LocalTime.of(9, 0), originZone = "UTC",
                    endTime = LocalTime.of(11, 0), recurrence = rule))
            }
            LocalEvents(context, name).use { store ->
                val saved = store.all().single()
                assertEquals(rule, saved.recurrence)
                assertEquals(LocalTime.of(11, 0), saved.endTime)
                assertEquals(listOf(date, date.plusDays(3), date.plusDays(6)),
                    saved.occurrencesIn(date, date.plusDays(10)).map { it.date })
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun cancellingOneOccurrenceSurvivesReopenAndWholeDeletionPreservesNeighbours() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "delete-${System.nanoTime()}.db"
        val first = LocalDate.of(2027, 6, 1)
        val skipped = first.plusDays(2)
        try {
            var seriesId = 0L
            var neighbourId = 0L
            LocalEvents(context, name).use { store ->
                seriesId = store.save(CalendarEvent(title = "Course", date = first, time = LocalTime.of(9, 0),
                    recurrence = RecurrenceRule(RecurrenceUnit.Days, 1)))
                neighbourId = store.save(CalendarEvent(title = "Keep", date = first))
                assertTrue(store.cancelOccurrence(seriesId, skipped))
            }
            LocalEvents(context, name).use { store ->
                val series = store.all().single { it.id == seriesId }
                assertEquals(setOf(skipped), series.cancelledDates)
                assertEquals(listOf(first, first.plusDays(1), first.plusDays(3)),
                    series.occurrencesIn(first, first.plusDays(3)).map { it.date })
                assertTrue(store.delete(seriesId))
                assertEquals(listOf(neighbourId), store.all().map { it.id })
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun savedFiniteV3SeriesRetainsItsBoundAfterUpgrade() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "finite-v3-${System.nanoTime()}.db"
        try {
            SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).also { it.parentFile?.mkdirs() }, null).use { old ->
                old.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, event_date TEXT NOT NULL, event_time TEXT, origin_zone TEXT NOT NULL, end_date TEXT NOT NULL, end_time TEXT, recurrence_unit TEXT, recurrence_interval INTEGER, recurrence_until TEXT, recurrence_count INTEGER)")
                old.insertOrThrow("events", null, ContentValues().apply {
                    put("id", 53L); put("title", "Legacy Course"); put("description", "Original")
                    put("event_date", "2027-06-01"); put("event_time", "09:00"); put("origin_zone", "UTC")
                    put("end_date", "2027-06-01"); put("end_time", "10:00")
                    put("recurrence_unit", "Days"); put("recurrence_interval", 1); put("recurrence_count", 3)
                })
                old.version = 3
            }
            LocalEvents(context, name).use { store ->
                val saved = store.all().single()
                assertEquals(53L, saved.id)
                assertEquals(3, saved.recurrence?.count)
                assertEquals(3, saved.occurrencesIn(LocalDate.of(2027, 6, 1), LocalDate.of(2027, 6, 5)).size)
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun existingV4FiniteRuleAndCancellationUpgradeWithoutDataLoss() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "finite-v4-${System.nanoTime()}.db"
        val start = LocalDate.parse("2027-06-01")
        try {
            SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).also { it.parentFile?.mkdirs() }, null).use { old ->
                old.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, event_date TEXT NOT NULL, event_time TEXT, origin_zone TEXT NOT NULL, end_date TEXT NOT NULL, end_time TEXT, recurrence_unit TEXT, recurrence_interval INTEGER, recurrence_until TEXT, recurrence_count INTEGER)")
                old.execSQL("CREATE TABLE cancelled_occurrences (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, PRIMARY KEY(series_id, nominal_date))")
                old.insertOrThrow("events", null, ContentValues().apply {
                    put("id", 78L); put("title", "Original"); put("description", "Do not lose")
                    put("event_date", start.toString()); putNull("event_time"); put("origin_zone", "UTC")
                    put("end_date", start.toString()); putNull("end_time")
                    put("recurrence_unit", "Days"); put("recurrence_interval", 1); put("recurrence_count", 3)
                })
                old.insertOrThrow("cancelled_occurrences", null, ContentValues().apply {
                    put("series_id", 78L); put("nominal_date", start.plusDays(1).toString())
                })
                old.version = 4
            }
            LocalEvents(context, name).use { store ->
                assertEquals(8, store.readableDatabase.version)
                val saved = store.all().single()
                assertTrue(saved.reminders.isEmpty())
                assertEquals(78L, saved.id)
                assertEquals("Do not lose", saved.description)
                assertEquals(RecurrenceRule(RecurrenceUnit.Days, 1, count = 3), saved.recurrence)
                assertEquals(setOf(start.plusDays(1)), saved.cancelledDates)
                assertEquals(listOf(start, start.plusDays(2)), saved.occurrencesIn(start, start.plusDays(4)).map { it.date })
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun oneOccurrenceEditSurvivesReopenWithoutChangingTheStoredSeries() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "occurrence-edit-${System.nanoTime()}.db"
        val start = LocalDate.parse("2027-06-01")
        val nominal = start.plusDays(2)
        try {
            var id = 0L
            LocalEvents(context, name).use { store ->
                id = store.save(CalendarEvent(title = "Course", description = "Base", date = start,
                    time = LocalTime.of(9, 0), recurrence = RecurrenceRule(RecurrenceUnit.Days, 1)))
                val selected = store.all().single().occurrencesIn(nominal, nominal).single()
                assertFalse("One occurrence cannot silently change the series rule",
                    store.editOccurrence(id, nominal, selected.copy(recurrence = RecurrenceRule(RecurrenceUnit.Weeks, 1))))
                assertTrue(store.all().single().occurrenceEdits.isEmpty())
                val edited = selected.copy(title = "Custom", description = "Local", date = start.plusDays(3),
                        time = LocalTime.of(11, 0), endDate = start.plusDays(3), endTime = LocalTime.NOON)
                assertTrue(store.editOccurrence(id, nominal, edited))
            }
            LocalEvents(context, name).use { store ->
                val series = store.all().single()
                assertEquals(id, series.id)
                assertEquals(start, series.date)
                assertEquals("Course", series.title)
                val occurrences = series.occurrencesIn(start, start.plusDays(6))
                assertEquals(listOf(1, 2, 4, 4, 5, 6, 7), occurrences.map { it.date.dayOfMonth })
                assertEquals(nominal, occurrences.single { it.title == "Custom" }.nominalDate)
                assertEquals("Local", occurrences.single { it.title == "Custom" }.description)
                assertTrue(store.cancelOccurrence(id, nominal))
            }
            LocalEvents(context, name).use { store ->
                assertEquals(setOf(nominal), store.all().single().cancelledDates)
                assertEquals(listOf(1, 2, 4, 5, 6, 7),
                    store.all().single().occurrencesIn(start, start.plusDays(6)).map { it.date.dayOfMonth })
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun futureScopedRuleSurvivesReopenWithPriorDailyPositionsUnchanged() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "future-edit-${System.nanoTime()}.db"
        val first = LocalDate.parse("2027-06-01")
        val boundary = first.plusDays(2)
        try {
            var id = 0L
            LocalEvents(context, name).use { store ->
                id = store.save(CalendarEvent(title = "Course", date = first, time = LocalTime.of(9, 0),
                    recurrence = RecurrenceRule(RecurrenceUnit.Days, 1)))
                val selected = store.all().single().occurrencesIn(boundary, boundary).single()
                assertTrue(store.editSeries(id, boundary, selected.copy(recurrence = RecurrenceRule(RecurrenceUnit.Weeks, 1)),
                    EditScope.ThisAndFuture))
            }
            LocalEvents(context, name).use { store ->
                val series = store.all().single()
                assertEquals(id, series.id)
                assertEquals(first, series.date)
                assertEquals(listOf(1, 2, 3, 10, 17, 24),
                    series.occurrencesIn(first, first.plusDays(23)).map { it.date.dayOfMonth })
                assertEquals(listOf("Every day", "Every week"),
                    listOf(series.occurrencesIn(first, first).single().recurrence?.label(),
                        series.occurrencesIn(boundary, boundary).single().recurrence?.label()))
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun refusingAResetDoesNotChangeSavedExceptionsAndConfirmationIsAtomic() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "reset-${System.nanoTime()}.db"
        val first = LocalDate.parse("2027-06-01")
        val boundary = first.plusDays(2)
        try {
            LocalEvents(context, name).use { store ->
                val id = store.save(CalendarEvent(title = "Course", description = "Base", date = first,
                    time = LocalTime.of(9, 0), recurrence = RecurrenceRule(RecurrenceUnit.Days, 1)))
                val second = store.all().single().occurrencesIn(first.plusDays(1), first.plusDays(1)).single()
                assertTrue(store.editOccurrence(id, first.plusDays(1), second.copy(title = "Custom")))
                assertTrue(store.cancelOccurrence(id, first.plusDays(3)))
                val selected = store.all().single().occurrencesIn(boundary, boundary).single()
                val changed = selected.copy(time = LocalTime.of(10, 0), endTime = LocalTime.of(11, 0))
                assertFalse(store.editSeries(id, boundary, changed, EditScope.WholeSeries))
                assertEquals(1, store.all().single().occurrenceEdits.size)
                assertEquals(setOf(first.plusDays(3)), store.all().single().cancelledDates)
                assertTrue(store.editSeries(id, boundary, changed, EditScope.WholeSeries, confirmReset = true))
            }
            LocalEvents(context, name).use { store ->
                val series = store.all().single()
                assertEquals(first, series.date)
                assertTrue(series.occurrenceEdits.isEmpty())
                assertTrue(series.cancelledDates.isEmpty())
                assertEquals(listOf(1, 2, 3, 4, 5, 6),
                    series.occurrencesIn(first, first.plusDays(5)).map { it.date.dayOfMonth })
                assertEquals(List(6) { 10 }, series.occurrencesIn(first, first.plusDays(5)).map { it.time?.hour })
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun existingV5FiniteRuleUpgradesToV6WithoutChangingItsSavedBound() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "finite-v5-${System.nanoTime()}.db"
        try {
            SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).also { it.parentFile?.mkdirs() }, null).use { old ->
                old.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, event_date TEXT NOT NULL, event_time TEXT, origin_zone TEXT NOT NULL, end_date TEXT NOT NULL, end_time TEXT, recurrence_unit TEXT, recurrence_interval INTEGER, recurrence_until TEXT, recurrence_count INTEGER, recurrence_month_day INTEGER, recurrence_ordinal INTEGER, recurrence_weekday TEXT)")
                old.execSQL("CREATE TABLE cancelled_occurrences (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, PRIMARY KEY(series_id, nominal_date))")
                old.insertOrThrow("events", null, ContentValues().apply {
                    put("id", 92L); put("title", "Old Course"); put("description", "Keep")
                    put("event_date", "2027-06-01"); put("event_time", "09:00"); put("origin_zone", "UTC")
                    put("end_date", "2027-06-01"); put("end_time", "10:00")
                    put("recurrence_unit", "Days"); put("recurrence_interval", 1); put("recurrence_count", 3)
                })
                old.insertOrThrow("cancelled_occurrences", null, ContentValues().apply {
                    put("series_id", 92L); put("nominal_date", "2027-06-02")
                })
                old.version = 5
            }
            LocalEvents(context, name).use { store ->
                assertEquals(8, store.readableDatabase.version)
                val event = store.all().single()
                assertTrue(event.reminders.isEmpty())
                assertEquals(92L, event.id)
                assertEquals("Keep", event.description)
                assertEquals(3, event.recurrence?.count)
                assertEquals(listOf(1, 3), event.occurrencesIn(LocalDate.parse("2027-06-01"),
                    LocalDate.parse("2027-06-06")).map { it.date.dayOfMonth })
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun monthlyTargetAndInclusiveSpanSurviveReopenAndCancellation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "monthly-${System.nanoTime()}.db"
        val start = LocalDate.parse("2027-01-20")
        val rule = RecurrenceRule(RecurrenceUnit.Months, 2,
            monthTarget = MonthlyTarget(ordinal = 1, weekday = DayOfWeek.MONDAY))
        try {
            var id = 0L
            LocalEvents(context, name).use { store ->
                id = store.save(CalendarEvent(title = "Course", date = start, endDate = start.plusDays(2), recurrence = rule))
            }
            LocalEvents(context, name).use { store ->
                val saved = store.all().single()
                assertEquals(id, saved.id)
                assertEquals(rule, saved.recurrence)
                assertEquals(listOf("2027-02-01", "2027-04-05"),
                    saved.occurrencesIn(start, LocalDate.parse("2027-04-07")).map { it.date.toString() })
                assertEquals(listOf("2027-02-03", "2027-04-07"),
                    saved.occurrencesIn(start, LocalDate.parse("2027-04-07")).map { it.endDate.toString() })
                assertTrue(store.cancelOccurrence(id, LocalDate.parse("2027-04-05")))
            }
            LocalEvents(context, name).use { store ->
                val saved = store.all().single()
                assertEquals(setOf(LocalDate.parse("2027-04-05")), saved.cancelledDates)
                assertEquals(listOf(LocalDate.parse("2027-02-01")),
                    saved.occurrencesIn(start, LocalDate.parse("2027-04-07")).map { it.date })
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun foldElapsedDurationSurvivesReopenAndDisplaysTheLaterEndInstant() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "fold-duration-${System.nanoTime()}.db"
        try {
            val chosen = requireNotNull(validateEvent("Night", "2026-10-25", false, "02:30",
                zone = "Europe/Paris", endDateInput = "2026-10-25", endTimeInput = "02:30"))
            LocalEvents(context, name).use { it.save(chosen) }
            LocalEvents(context, name).use { store ->
                val saved = store.all().single()
                assertEquals(60L, saved.elapsedMinutes)
                assertEquals(LocalTime.of(0, 30), saved.inDisplayZone(java.time.ZoneId.of("UTC")).time)
                assertEquals(LocalTime.of(1, 30), saved.inDisplayZone(java.time.ZoneId.of("UTC")).endTime)
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun existingV6DatabaseUpgradesWithoutLosingOverridesOrRevisions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "v6-to-v7-${System.nanoTime()}.db"
        try {
            SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name).also { it.parentFile?.mkdirs() }, null).use { old ->
                old.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, event_date TEXT NOT NULL, event_time TEXT, origin_zone TEXT NOT NULL, end_date TEXT NOT NULL, end_time TEXT, recurrence_unit TEXT, recurrence_interval INTEGER, recurrence_until TEXT, recurrence_count INTEGER, recurrence_month_day INTEGER, recurrence_ordinal INTEGER, recurrence_weekday TEXT)")
                old.execSQL("CREATE TABLE cancelled_occurrences (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, PRIMARY KEY(series_id, nominal_date))")
                old.execSQL("CREATE TABLE occurrence_edits (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, title TEXT, description TEXT, actual_date TEXT, actual_time TEXT, end_date TEXT, end_time TEXT, PRIMARY KEY(series_id, nominal_date))")
                old.execSQL("CREATE TABLE series_revisions (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, event_date TEXT NOT NULL, event_time TEXT, origin_zone TEXT NOT NULL, end_date TEXT NOT NULL, end_time TEXT, recurrence_unit TEXT, recurrence_interval INTEGER, recurrence_until TEXT, recurrence_count INTEGER, recurrence_month_day INTEGER, recurrence_ordinal INTEGER, recurrence_weekday TEXT, PRIMARY KEY(series_id, nominal_date))")
                old.insertOrThrow("events", null, ContentValues().apply {
                    put("id", 123L); put("title", "Course"); put("description", "Keep")
                    put("event_date", "2027-06-01"); put("event_time", "09:00"); put("origin_zone", "UTC")
                    put("end_date", "2027-06-01"); put("end_time", "10:00")
                    put("recurrence_unit", "Days"); put("recurrence_interval", 1)
                })
                old.insertOrThrow("occurrence_edits", null, ContentValues().apply {
                    put("series_id", 123L); put("nominal_date", "2027-06-02"); put("title", "Custom")
                })
                old.insertOrThrow("series_revisions", null, ContentValues().apply {
                    put("series_id", 123L); put("nominal_date", "2027-06-03"); put("title", "Course")
                    put("description", "Keep"); put("event_date", "2027-06-03"); put("event_time", "09:00")
                    put("origin_zone", "UTC"); put("end_date", "2027-06-03"); put("end_time", "10:00")
                    put("recurrence_unit", "Weeks"); put("recurrence_interval", 1)
                })
                old.version = 6
            }
            LocalEvents(context, name).use { store ->
                assertEquals(8, store.readableDatabase.version)
                val series = store.all().single()
                assertTrue(series.reminders.isEmpty())
                assertEquals(123L, series.id)
                assertEquals("Custom", series.occurrenceEdits[LocalDate.parse("2027-06-02")]?.title)
                assertEquals(LocalDate.parse("2027-06-03"), series.futureRevisions.single().from)
                assertEquals(RecurrenceUnit.Weeks, series.futureRevisions.single().template.recurrence?.unit)
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun customEndSurvivesClosingAndReopening() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "end-${System.nanoTime()}.db"
        try {
            LocalEvents(context, name).use { it.save(requireNotNull(validateEvent("Night", "2027-02-06", false, "23:30", endDateInput = "2027-02-07", endTimeInput = "01:15"))) }
            LocalEvents(context, name).use {
                val saved = it.all().single()
                assertEquals(LocalDate.parse("2027-02-07"), saved.endDate)
                assertEquals(LocalTime.of(1, 15), saved.endTime)
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun savedEventSurvivesClosingAndReopeningItsPrivateStore() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "f01-${System.nanoTime()}.db"
        try {
            LocalEvents(context, name).use { first ->
                assertTrue(first.all().isEmpty())
                first.save(CalendarEvent(title = "Dentist", description = "Checkup", date = LocalDate.parse("2028-02-15"), time = LocalTime.of(9, 30), originZone = "UTC"))
            }
            LocalEvents(context, name).use { reopened ->
                val saved = reopened.all().single()
                assertEquals("Dentist", saved.title)
                assertEquals("Checkup", saved.description)
                assertEquals(LocalDate.parse("2028-02-15"), saved.date)
                assertEquals(LocalTime.of(9, 30), saved.time)
                assertEquals("UTC", saved.originZone)
            }
        } finally { context.deleteDatabase(name) }
    }
}
