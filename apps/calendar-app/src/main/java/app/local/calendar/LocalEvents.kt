package app.local.calendar

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Unknown or future schema versions must fail closed, never silently rewrite private data. */
internal fun isSupportedDbUpgrade(oldVersion: Int, newVersion: Int): Boolean =
    newVersion in 7..8 && oldVersion in 1 until newVersion

/** V1 stored only starts; the v2 end is the same actual elapsed hour used by the original upgrade. */
internal fun legacyV1End(date: LocalDate, time: LocalTime?, zone: String): Pair<LocalDate, LocalTime?> {
    val end = time?.let { date.atTime(it).atZone(ZoneId.of(zone)).plusHours(1) }
    return (end?.toLocalDate() ?: date) to end?.toLocalTime()
}

/** Derive a nominal field-level exception before opening a write transaction. */
internal fun occurrenceEditFor(series: CalendarEvent, nominal: LocalDate, edited: CalendarEvent): OccurrenceEdit? {
    if (edited.recurrence != series.inheritedOccurrence(nominal)?.recurrence) return null
    return runCatching { series.withOccurrenceEdit(nominal, edited).occurrenceEdits.getValue(nominal) }.getOrNull()
}

internal fun dropsExceptions(before: CalendarEvent, after: CalendarEvent): Boolean =
    (before.occurrenceEdits.keys - after.occurrenceEdits.keys).isNotEmpty() ||
        (before.cancelledDates - after.cancelledDates).isNotEmpty()

internal fun canCancelOccurrence(series: CalendarEvent, date: LocalDate): Boolean =
    series.recurrence != null && series.copy(occurrenceEdits = emptyMap()).occurrencesIn(date, date)
        .any { it.nominalDate == date }

/** A declined reset never reaches the SQLite write path. */
internal fun seriesEditFor(before: CalendarEvent, nominal: LocalDate, edited: CalendarEvent,
    scope: EditScope, confirmReset: Boolean): CalendarEvent? {
    val after = runCatching { before.withSeriesEdit(nominal, edited, scope) }.getOrNull() ?: return null
    if (!confirmReset && dropsExceptions(before, after)) return null
    return after
}

/** Calendar-owned private storage; never use the system Calendar Provider. */
class LocalEvents(context: Context, name: String = "personal-calendar.db") : SQLiteOpenHelper(
    context.applicationContext, name, null, 8,
    // Android's default corruption handler deletes the database. Leave it intact instead.
    { _ -> },
) {
    private val eventFields = arrayOf("title", "description", "event_date", "event_time", "origin_zone",
        "end_date", "end_time", "recurrence_unit", "recurrence_interval", "recurrence_until",
        "recurrence_count", "recurrence_month_day", "recurrence_ordinal", "recurrence_weekday", "elapsed_minutes")

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE events (id INTEGER PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, event_date TEXT NOT NULL, event_time TEXT, origin_zone TEXT NOT NULL, end_date TEXT NOT NULL, end_time TEXT, recurrence_unit TEXT, recurrence_interval INTEGER, recurrence_until TEXT, recurrence_count INTEGER, recurrence_month_day INTEGER, recurrence_ordinal INTEGER, recurrence_weekday TEXT, elapsed_minutes INTEGER, reminder_mask INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE cancelled_occurrences (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, PRIMARY KEY(series_id, nominal_date))")
        db.execSQL("CREATE TABLE occurrence_edits (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, title TEXT, description TEXT, actual_date TEXT, actual_time TEXT, end_date TEXT, end_time TEXT, elapsed_minutes INTEGER, PRIMARY KEY(series_id, nominal_date))")
        db.execSQL("CREATE TABLE series_revisions (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, event_date TEXT NOT NULL, event_time TEXT, origin_zone TEXT NOT NULL, end_date TEXT NOT NULL, end_time TEXT, recurrence_unit TEXT, recurrence_interval INTEGER, recurrence_until TEXT, recurrence_count INTEGER, recurrence_month_day INTEGER, recurrence_ordinal INTEGER, recurrence_weekday TEXT, elapsed_minutes INTEGER, PRIMARY KEY(series_id, nominal_date))")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (!isSupportedDbUpgrade(oldVersion, newVersion))
            throw IllegalStateException("Unsupported calendar data version $oldVersion")
        // SQLiteOpenHelper wraps the ordered steps in one transaction; failure preserves the old version.
        migrateV1Ends(db, oldVersion)
        migrateV2Recurrence(db, oldVersion)
        migrateV3Cancellations(db, oldVersion)
        migrateV4MonthlyTargets(db, oldVersion)
        migrateV5ScopedEdits(db, oldVersion)
        migrateElapsedMinutes(db, oldVersion)
        migrateReminderMask(db, newVersion)
    }

    private fun migrateElapsedMinutes(db: SQLiteDatabase, oldVersion: Int) {
        if (oldVersion >= 7) return
        db.execSQL("ALTER TABLE events ADD COLUMN elapsed_minutes INTEGER")
        db.execSQL("ALTER TABLE series_revisions ADD COLUMN elapsed_minutes INTEGER")
        db.execSQL("ALTER TABLE occurrence_edits ADD COLUMN elapsed_minutes INTEGER")
    }

    private fun migrateReminderMask(db: SQLiteDatabase, newVersion: Int) {
        if (newVersion >= 8) db.execSQL("ALTER TABLE events ADD COLUMN reminder_mask INTEGER NOT NULL DEFAULT 0")
    }

    private fun migrateV1Ends(db: SQLiteDatabase, oldVersion: Int) {
        if (oldVersion != 1) return
        db.execSQL("ALTER TABLE events ADD COLUMN end_date TEXT")
        db.execSQL("ALTER TABLE events ADD COLUMN end_time TEXT")
        backfillV1Ends(db)
    }

    private fun backfillV1Ends(db: SQLiteDatabase) {
        db.query("events", arrayOf("id", "event_date", "event_time", "origin_zone"), null, null, null, null, null).use { rows ->
            while (rows.moveToNext()) backfillV1End(db, rows)
        }
    }

    private fun backfillV1End(db: SQLiteDatabase, row: Cursor) {
        val date = LocalDate.parse(row.getString(1))
        val hour = row.getString(2)?.let(LocalTime::parse)
        val (endDate, endHour) = legacyV1End(date, hour, row.getString(3))
        val values = ContentValues().apply {
            put("end_date", endDate.toString())
            put("end_time", endHour?.toString())
        }
        check(db.update("events", values, "id=?", arrayOf(row.getLong(0).toString())) == 1)
    }

    private fun migrateV2Recurrence(db: SQLiteDatabase, oldVersion: Int) {
        if (oldVersion > 2) return
        db.execSQL("ALTER TABLE events ADD COLUMN recurrence_unit TEXT")
        db.execSQL("ALTER TABLE events ADD COLUMN recurrence_interval INTEGER")
        db.execSQL("ALTER TABLE events ADD COLUMN recurrence_until TEXT")
        db.execSQL("ALTER TABLE events ADD COLUMN recurrence_count INTEGER")
    }

    private fun migrateV3Cancellations(db: SQLiteDatabase, oldVersion: Int) {
        if (oldVersion <= 3)
            db.execSQL("CREATE TABLE cancelled_occurrences (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, PRIMARY KEY(series_id, nominal_date))")
    }

    private fun migrateV4MonthlyTargets(db: SQLiteDatabase, oldVersion: Int) {
        if (oldVersion > 4) return
        db.execSQL("ALTER TABLE events ADD COLUMN recurrence_month_day INTEGER")
        db.execSQL("ALTER TABLE events ADD COLUMN recurrence_ordinal INTEGER")
        db.execSQL("ALTER TABLE events ADD COLUMN recurrence_weekday TEXT")
    }

    private fun migrateV5ScopedEdits(db: SQLiteDatabase, oldVersion: Int) {
        if (oldVersion > 5) return
        db.execSQL("CREATE TABLE occurrence_edits (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, title TEXT, description TEXT, actual_date TEXT, actual_time TEXT, end_date TEXT, end_time TEXT, PRIMARY KEY(series_id, nominal_date))")
        db.execSQL("CREATE TABLE series_revisions (series_id INTEGER NOT NULL, nominal_date TEXT NOT NULL, title TEXT NOT NULL, description TEXT NOT NULL, event_date TEXT NOT NULL, event_time TEXT, origin_zone TEXT NOT NULL, end_date TEXT NOT NULL, end_time TEXT, recurrence_unit TEXT, recurrence_interval INTEGER, recurrence_until TEXT, recurrence_count INTEGER, recurrence_month_day INTEGER, recurrence_ordinal INTEGER, recurrence_weekday TEXT, PRIMARY KEY(series_id, nominal_date))")
    }

    private fun monthlyTargetFromColumns(rows: Cursor, start: Int): MonthlyTarget? =
        rows.getString(start + 7).takeIf { it == RecurrenceUnit.Months.name }
            ?.let { readMonthlyTarget(rows, start) }

    private fun readMonthlyTarget(rows: Cursor, start: Int): MonthlyTarget =
        if (!rows.isNull(start + 11)) MonthlyTarget(dayOfMonth = rows.getInt(start + 11)) else
            MonthlyTarget(ordinal = rows.getInt(start + 12).takeUnless { rows.isNull(start + 12) },
                weekday = rows.getString(start + 13)?.let(DayOfWeek::valueOf))

    private fun eventFromColumns(rows: Cursor, start: Int, id: Long): CalendarEvent {
        val target = monthlyTargetFromColumns(rows, start)
        return CalendarEvent(id = id, title = rows.getString(start), description = rows.getString(start + 1),
            date = LocalDate.parse(rows.getString(start + 2)), time = rows.getString(start + 3)?.let(LocalTime::parse),
            originZone = rows.getString(start + 4), endDate = LocalDate.parse(rows.getString(start + 5)),
            endTime = rows.getString(start + 6)?.let(LocalTime::parse),
            recurrence = rows.getString(start + 7)?.let { RecurrenceRule(RecurrenceUnit.valueOf(it),
                rows.getInt(start + 8), rows.getString(start + 9)?.let(LocalDate::parse),
                rows.getInt(start + 10).takeUnless { rows.isNull(start + 10) }, target) },
            elapsedMinutes = rows.getLong(start + 14).takeUnless { rows.isNull(start + 14) })
    }

    private fun readCancelled(db: SQLiteDatabase) =
        db.query("cancelled_occurrences", arrayOf("series_id", "nominal_date"), null, null, null, null, null).use { rows ->
            buildMap<Long, MutableSet<LocalDate>> {
                while (rows.moveToNext()) getOrPut(rows.getLong(0)) { mutableSetOf() }
                    .add(LocalDate.parse(rows.getString(1)))
            }
        }

    private fun readEdits(db: SQLiteDatabase) =
        db.query("occurrence_edits", arrayOf("series_id", "nominal_date", "title", "description", "actual_date", "actual_time", "end_date", "end_time", "elapsed_minutes"), null, null, null, null, null).use { rows ->
            buildMap<Long, MutableMap<LocalDate, OccurrenceEdit>> {
                while (rows.moveToNext()) getOrPut(rows.getLong(0)) { mutableMapOf() }[LocalDate.parse(rows.getString(1))] =
                    OccurrenceEdit(title = rows.getString(2), description = rows.getString(3),
                        date = rows.getString(4)?.let(LocalDate::parse), time = rows.getString(5)?.let(LocalTime::parse),
                        endDate = rows.getString(6)?.let(LocalDate::parse), endTime = rows.getString(7)?.let(LocalTime::parse),
                        elapsedMinutes = rows.getLong(8).takeUnless { rows.isNull(8) })
            }
        }

    private fun readRevisions(db: SQLiteDatabase) =
        db.query("series_revisions", arrayOf("series_id", "nominal_date", *eventFields),
            null, null, null, null, "nominal_date").use { rows ->
            buildMap<Long, MutableList<SeriesRevision>> {
                while (rows.moveToNext()) getOrPut(rows.getLong(0)) { mutableListOf() }.add(
                    SeriesRevision(LocalDate.parse(rows.getString(1)), eventFromColumns(rows, 2, rows.getLong(0))))
            }
        }

    fun all(): List<CalendarEvent> {
        val db = readableDatabase
        val cancelled = readCancelled(db)
        val edits = readEdits(db)
        val revisions = readRevisions(db)
        return db.query("events", arrayOf("id", *eventFields, "reminder_mask"), null, null, null, null,
            "event_date, event_time, id").use { rows ->
            buildList {
                while (rows.moveToNext()) {
                    val id = rows.getLong(0)
                    add(eventFromColumns(rows, 1, id).copy(
                        reminders = remindersFromMask(rows.getInt(1 + eventFields.size)),
                        cancelledDates = cancelled[id].orEmpty().toSet(),
                        occurrenceEdits = edits[id].orEmpty().toMap(),
                        futureRevisions = revisions[id].orEmpty().toList()))
                }
            }
        }
    }

    private fun occurrenceValues(id: Long, nominal: LocalDate, change: OccurrenceEdit): ContentValues =
        ContentValues().apply {
            put("series_id", id); put("nominal_date", nominal.toString())
            put("title", change.title); put("description", change.description)
            put("actual_date", change.date?.toString()); put("actual_time", change.time?.toString())
            put("end_date", change.endDate?.toString()); put("end_time", change.endTime?.toString())
            put("elapsed_minutes", change.elapsedMinutes)
        }

    private fun recurringSeries(id: Long): CalendarEvent? =
        all().singleOrNull { it.id == id && it.recurrence != null }

    /** Commit a single field-level exception without changing the series row or other positions. */
    fun editOccurrence(id: Long, nominal: LocalDate, edited: CalendarEvent): Boolean {
        val change = recurringSeries(id)?.let { occurrenceEditFor(it, nominal, edited) } ?: return false
        return storeOccurrence(id, nominal, change, edited.reminders)
    }

    private fun storeOccurrence(id: Long, nominal: LocalDate, change: OccurrenceEdit, reminders: Set<ReminderDelay>): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val inserted = writeOccurrenceException(db, id, nominal, change)
            if (inserted) {
                check(db.update("events", ContentValues().apply { put("reminder_mask", reminders.reminderMask()) },
                    "id=?", arrayOf(id.toString())) == 1)
                db.setTransactionSuccessful()
            }
            inserted
        } finally { db.endTransaction() }
    }

    private fun writeOccurrenceException(db: SQLiteDatabase, id: Long, nominal: LocalDate, change: OccurrenceEdit): Boolean {
        if (change == OccurrenceEdit()) {
            db.delete("occurrence_edits", "series_id=? AND nominal_date=?", arrayOf(id.toString(), nominal.toString()))
            return true
        }
        return db.insertWithOnConflict("occurrence_edits", null, occurrenceValues(id, nominal, change),
            SQLiteDatabase.CONFLICT_REPLACE) > 0
    }

    private fun replaceRevisions(db: SQLiteDatabase, id: Long, revisions: List<SeriesRevision>) {
        db.delete("series_revisions", "series_id=?", arrayOf(id.toString()))
        revisions.forEach { revision ->
            db.insertOrThrow("series_revisions", null, eventValues(revision.template).apply {
                put("series_id", id); put("nominal_date", revision.from.toString())
            })
        }
    }

    private fun replaceEdits(db: SQLiteDatabase, id: Long, edits: Map<LocalDate, OccurrenceEdit>) {
        db.delete("occurrence_edits", "series_id=?", arrayOf(id.toString()))
        edits.forEach { (date, change) ->
            db.insertOrThrow("occurrence_edits", null, occurrenceValues(id, date, change))
        }
    }

    private fun replaceCancellations(db: SQLiteDatabase, id: Long, dates: Set<LocalDate>) {
        db.delete("cancelled_occurrences", "series_id=?", arrayOf(id.toString()))
        dates.forEach { date ->
            db.insertOrThrow("cancelled_occurrences", null, ContentValues().apply {
                put("series_id", id); put("nominal_date", date.toString())
            })
        }
    }

    /** Replace the linked series snapshot atomically; a refused reset never changes persistent data. */
    fun editSeries(id: Long, nominal: LocalDate, edited: CalendarEvent, scope: EditScope,
        confirmReset: Boolean = false): Boolean {
        val after = recurringSeries(id)?.let { seriesEditFor(it, nominal, edited, scope, confirmReset) }
            ?: return false
        return storeSeries(id, after.copy(reminders = edited.reminders))
    }

    private fun storeSeries(id: Long, after: CalendarEvent): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            check(db.update("events", rootValues(after), "id=?", arrayOf(id.toString())) == 1)
            replaceRevisions(db, id, after.futureRevisions)
            replaceEdits(db, id, after.occurrenceEdits)
            replaceCancellations(db, id, after.cancelledDates)
            db.setTransactionSuccessful()
            true
        } finally { db.endTransaction() }
    }

    fun cancelOccurrence(id: Long, date: LocalDate): Boolean {
        if (all().singleOrNull { it.id == id }?.let { canCancelOccurrence(it, date) } != true) return false
        return storeCancellation(id, date)
    }

    private fun storeCancellation(id: Long, date: LocalDate): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            db.insertOrThrow("cancelled_occurrences", null, ContentValues().apply {
                put("series_id", id); put("nominal_date", date.toString())
            })
            db.setTransactionSuccessful()
            true
        } finally { db.endTransaction() }
    }

    fun delete(id: Long): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            db.delete("cancelled_occurrences", "series_id=?", arrayOf(id.toString()))
            db.delete("occurrence_edits", "series_id=?", arrayOf(id.toString()))
            db.delete("series_revisions", "series_id=?", arrayOf(id.toString()))
            val removed = db.delete("events", "id=?", arrayOf(id.toString())) == 1
            if (removed) db.setTransactionSuccessful()
            removed
        } finally { db.endTransaction() }
    }

    private fun eventValues(event: CalendarEvent): ContentValues = ContentValues().apply {
            put("title", event.title)
            put("description", event.description)
            put("event_date", event.date.toString())
            put("event_time", event.time?.toString())
            put("origin_zone", event.originZone)
            put("end_date", event.endDate.toString())
            put("end_time", event.endTime?.toString())
            put("recurrence_unit", event.recurrence?.unit?.name)
            put("recurrence_interval", event.recurrence?.interval)
            put("recurrence_until", event.recurrence?.until?.toString())
            put("recurrence_count", event.recurrence?.count)
            put("recurrence_month_day", event.recurrence?.monthTarget?.dayOfMonth)
            put("recurrence_ordinal", event.recurrence?.monthTarget?.ordinal)
            put("recurrence_weekday", event.recurrence?.monthTarget?.weekday?.name)
            put("elapsed_minutes", event.elapsedMinutes)
        }

    internal fun <T> atomicSave(write: () -> T): T {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            write().also { db.setTransactionSuccessful() }
        } finally { db.endTransaction() }
    }

    internal fun replaceFromBackup(expected: List<CalendarEvent>, imported: List<CalendarEvent>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            check(all() == expected) { "Calendar changed since the recovery copy" }
            for (table in listOf("occurrence_edits", "cancelled_occurrences", "series_revisions", "events")) {
                db.delete(table, null, null)
            }
            imported.forEach { event ->
                db.insertOrThrow("events", null, rootValues(event).apply { put("id", event.id) })
                replaceEdits(db, event.id, event.occurrenceEdits)
                replaceCancellations(db, event.id, event.cancelledDates)
                replaceRevisions(db, event.id, event.futureRevisions)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    private fun rootValues(event: CalendarEvent) = eventValues(event).apply { put("reminder_mask", event.reminders.reminderMask()) }

    fun save(event: CalendarEvent): Long {
        val values = rootValues(event)
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val id = if (event.id > 0) {
                check(db.update("events", values, "id=?", arrayOf(event.id.toString())) == 1) { "Event no longer exists" }
                event.id
            } else db.insertOrThrow("events", null, values)
            db.setTransactionSuccessful()
            id
        } finally { db.endTransaction() }
    }
}
