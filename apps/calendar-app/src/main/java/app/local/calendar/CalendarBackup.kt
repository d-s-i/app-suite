package app.local.calendar

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Versioned Calendar document, independent of the private database schema. */
internal object CalendarBackup {
    private const val MAGIC = 0x43414C42 // CALB
    private const val VERSION = 2

    fun write(output: OutputStream, events: List<CalendarEvent>) {
        val out = DataOutputStream(output.buffered())
        out.writeInt(MAGIC)
        val version = if (events.any { it.reminders.isNotEmpty() }) VERSION else 1
        out.writeInt(version)
        out.items(events) { event ->
            writeLong(event.id)
            fields(event)
            if (version >= 2) writeInt(event.reminders.reminderMask())
            items(event.cancelledDates) { text(it.toString()) }
            items(event.occurrenceEdits.entries) { (nominal, edit) ->
                text(nominal.toString()); text(edit.title); text(edit.description)
                timing(edit.date, edit.time, edit.endDate, edit.endTime, edit.elapsedMinutes)
            }
            items(event.futureRevisions) { revision -> text(revision.from.toString()); fields(revision.template) }
        }
        out.flush()
    }

    fun read(input: InputStream): List<CalendarEvent> {
        val reader = DataInputStream(input.buffered())
        val version = reader.readVersion()
        val identities = mutableSetOf<Long>()
        val events = reader.items { event(identities, version) }
        require(reader.read() == -1) { "Unexpected trailing data" }
        return events
    }

    private fun DataInputStream.event(identities: MutableSet<Long>, version: Int): CalendarEvent {
        val id = readLong()
        require(id > 0 && identities.add(id))
        val root = fields(id).let { if (version >= 2) it.copy(reminders = remindersFromMask(readInt())) else it }
        val cancelled = items { date() }.toSetChecked()
        val edits = items { edit() }
        require(edits.map { it.first }.toSet().size == edits.size)
        val revisions = items { SeriesRevision(date(), fields(id)) }
        require(revisions.zipWithNext().all { (a, b) -> a.from < b.from })
        validateSeriesMetadata(root, cancelled, edits, revisions)
        edits.forEach { (nominal, edit) ->
            val template = revisions.lastOrNull { it.from <= nominal }?.template ?: root
            Timing(edit.date, edit.time, edit.endDate, edit.endTime, edit.elapsedMinutes)
                .validateTimedRange(ZoneId.of(template.originZone))
        }
        return root.copy(cancelledDates = cancelled, occurrenceEdits = edits.toMap(), futureRevisions = revisions)
    }

    private fun DataInputStream.edit(): Pair<LocalDate, OccurrenceEdit> {
        val nominal = date()
        val title = text(); val description = text()
        require(title?.isNotBlank() != false)
        val t = timing()
        require(listOf(title, description, t.date).any { it != null })
        return nominal to OccurrenceEdit(title, description, t.date, t.time, t.endDate, t.endTime, t.elapsed)
    }

    private fun DataInputStream.readVersion(): Int {
        require(readInt() == MAGIC) { "Unsupported Calendar file" }
        return readInt().also { require(it in 1..VERSION) { "Unsupported Calendar file" } }
    }

    private fun validateSeriesMetadata(event: CalendarEvent, cancelled: Set<LocalDate>,
        edits: List<Pair<LocalDate, OccurrenceEdit>>, revisions: List<SeriesRevision>) {
        val positions = cancelled.asSequence() + edits.asSequence().map { it.first } + revisions.asSequence().map { it.from }
        require(positions.all { event.recurrence != null && it >= event.date })
    }

    private fun DataOutputStream.fields(event: CalendarEvent) {
        text(event.title); text(event.description); text(event.originZone)
        timing(event.date, event.time, event.endDate, event.endTime, event.elapsedMinutes)
        val rule = event.recurrence
        text(rule?.unit?.name)
        if (rule != null) {
            writeInt(rule.interval); text(rule.until?.toString()); writeInt(rule.count ?: 0)
            val target = rule.monthTarget
            writeInt(target?.dayOfMonth ?: 0); writeInt(target?.ordinal ?: 0); text(target?.weekday?.name)
        }
    }

    private fun DataInputStream.fields(id: Long): CalendarEvent {
        val title = requiredText().also { require(it.isNotBlank()) }
        val description = requiredText()
        val zone = requiredText().also { ZoneId.of(it) }
        val t = timing()
        val date = requireNotNull(t.date)
        // Construct the recurrence only after all of its fields are present.
        val rule = text()?.let { unitName ->
            val unit = RecurrenceUnit.valueOf(unitName)
            val interval = readInt(); val until = text()?.let(LocalDate::parse); val count = optionalInt()
            val day = optionalInt(); val ordinal = optionalInt(); val weekday = text()?.let(DayOfWeek::valueOf)
            val target = if (day == null && ordinal == null && weekday == null) null else MonthlyTarget(day, ordinal, weekday)
            require(until == null || until >= date)
            RecurrenceRule(unit, interval, until, count, target)
        }
        val event = CalendarEvent(id, title, description, date, t.time, zone, requireNotNull(t.endDate), t.endTime, t.elapsed, rule)
        t.validateTimedRange(ZoneId.of(zone), event.firstOccurrenceDate())
        return event
    }

    private data class Timing(val date: LocalDate?, val time: LocalTime?, val endDate: LocalDate?, val endTime: LocalTime?, val elapsed: Long?)

    private fun DataInputStream.timing(): Timing {
        val start = text()?.let(LocalDate::parse); val time = text()?.let(LocalTime::parse)
        val end = text()?.let(LocalDate::parse); val endTime = text()?.let(LocalTime::parse)
        val elapsed = readLong().let { if (it == -1L) null else it.also { require(it > 0) } }
        return Timing(start, time, end, endTime, elapsed).also(::validateTiming)
    }

    private fun validateTiming(timing: Timing) {
        val (start, time, end, endTime, elapsed) = timing
        require((start == null) == (end == null) && (time == null) == (endTime == null))
        if (start == null) require(time == null)
        if (time == null) validateAllDay(start, end, elapsed)
    }

    private fun Timing.validateTimedRange(zone: ZoneId, firstOccurrence: LocalDate? = date) {
        val clock = time ?: return
        val startDate = requireNotNull(date)
        val lastDate = requireNotNull(endDate)
        // Calendar display queries pad their windows for time-zone crossings.
        startDate.minusDays(2)
        lastDate.plusDays(2)
        val start = startDate.atTime(clock).atZone(zone)
        val end = lastDate.atTime(requireNotNull(endTime)).atZone(zone)
        // A stored elapsed time disambiguates a fold, where the end clock can read earlier.
        val latestEnd = if (elapsed == null) end else end.withLaterOffsetAtOverlap()
        require(latestEnd.isAfter(start))
        val minutes = elapsed ?: Duration.between(start.toInstant(), end.toInstant()).toMinutes()
        require(minutes > 0)
        val duration = Duration.ofMinutes(minutes)
        start.plus(duration).toLocalDate().plusDays(2)
        requireNotNull(firstOccurrence).atTime(clock).atZone(zone).plus(duration).toLocalDate().plusDays(2)
    }

    private fun validateAllDay(start: LocalDate?, end: LocalDate?, elapsed: Long?) {
        require(elapsed == null && (start == null || requireNotNull(end) >= start))
    }

    private fun DataOutputStream.timing(date: LocalDate?, time: LocalTime?, end: LocalDate?, endTime: LocalTime?, elapsed: Long?) {
        text(date?.toString()); text(time?.toString()); text(end?.toString()); text(endTime?.toString()); writeLong(elapsed ?: -1)
    }

    private fun DataOutputStream.text(value: String?) {
        writeInt(value?.length ?: -1)
        value?.forEach { writeChar(it.code) }
    }

    private fun DataInputStream.text(): String? {
        val length = readInt()
        if (length == -1) return null
        require(length >= 0)
        return buildString { repeat(length) { append(readChar()) } }
    }

    private fun DataInputStream.requiredText() = requireNotNull(text())
    private fun DataInputStream.date() = LocalDate.parse(requiredText())
    private fun DataInputStream.optionalInt() = readInt().takeUnless { it == 0 }
    private fun <T> List<T>.toSetChecked() = toSet().also { require(it.size == size) }
    private fun <T> DataOutputStream.items(items: Collection<T>, write: DataOutputStream.(T) -> Unit) {
        writeInt(items.size)
        items.forEach { write(it) }
    }
    private fun <T> DataInputStream.items(read: DataInputStream.() -> T): List<T> {
        val size = readInt()
        require(size >= 0)
        return buildList { repeat(size) { add(read(this@items)) } }
    }
}
