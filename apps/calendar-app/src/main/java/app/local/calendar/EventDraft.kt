package app.local.calendar

import java.time.LocalDate
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Stored event template; generated occurrences keep the same logical ID and a nominal date. */
data class CalendarEvent(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val date: LocalDate,
    val time: LocalTime? = null,
    val originZone: String = "UTC",
    val endDate: LocalDate = time?.let { date.atTime(it).atZone(ZoneId.of(originZone)).plusHours(1).toLocalDate() } ?: date,
    val endTime: LocalTime? = time?.let { date.atTime(it).atZone(ZoneId.of(originZone)).plusHours(1).toLocalTime() },
    /** Saved elapsed time distinguishes the second 02:30 in an autumn fold from the first. */
    val elapsedMinutes: Long? = null,
    val recurrence: RecurrenceRule? = null,
    val cancelledDates: Set<LocalDate> = emptySet(),
    val occurrenceEdits: Map<LocalDate, OccurrenceEdit> = emptyMap(),
    val futureRevisions: List<SeriesRevision> = emptyList(),
    /** Generated positions retain their original date even when individually moved. Not stored on the series row. */
    val nominalDate: LocalDate? = null,
    val reminders: Set<ReminderDelay> = emptySet(),
)

fun eventDateLabel(value: String, locale: Locale, compact: Boolean): String = runCatching {
    LocalDate.parse(value).format(DateTimeFormatter.ofPattern(if (compact) "EEE d MMM yyyy" else "EEEE d MMMM yyyy", locale))
        .replaceFirstChar { it.toString().uppercase(locale) }
}.getOrDefault(value)

fun eventEditorDateLabel(value: String, locale: Locale, today: LocalDate, compact: Boolean): String = runCatching {
    val chosen = LocalDate.parse(value)
    val pattern = when {
        chosen.year == today.year -> "EEEE, d MMMM"
        compact -> "EEE, d MMM yyyy"
        else -> "EEEE, d MMMM yyyy"
    }
    chosen.format(DateTimeFormatter.ofPattern(pattern, locale)).replaceFirstChar { it.toString().uppercase(locale) }
}.getOrDefault(value)

fun eventTimeLabel(value: String, locale: Locale, use24Hour: Boolean): String = runCatching {
    LocalTime.parse(value).format(DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a", locale))
}.getOrDefault(value)

internal fun eventDetailsDate(event: CalendarEvent, locale: Locale): String {
    val start = eventDateLabel(event.date.toString(), locale, compact = false)
    return if (event.date == event.endDate) start
        else "$start – ${eventDateLabel(event.endDate.toString(), locale, compact = false)}"
}

/** Différence en jours calendaires entre aujourd'hui et la date de l'événement. */
internal fun daysUntil(date: LocalDate, today: LocalDate): Long =
    Duration.between(today.atStartOfDay(), date.atStartOfDay()).toDays()

/** Libellé relatif de la date d'un rappel : Aujourd'hui, Demain, Hier, Dans X jours, sinon date complète. */
internal fun relativeEventDateLabel(date: LocalDate, today: LocalDate, locale: Locale): String {
    val days = daysUntil(date, today)
    return when {
        days == 0L -> "Today"
        days == 1L -> "Tomorrow"
        days in 2L..7L -> "In $days days"
        days == -1L -> "Yesterday"
        else -> eventDateLabel(date.toString(), locale, compact = false)
    }
}

internal fun eventDetailsTime(event: CalendarEvent, locale: Locale, is24Hour: Boolean): String {
    if (event.time == null) return "All day"
    val startHour = eventTimeLabel(event.time.toString(), locale, is24Hour)
    val endHour = eventTimeLabel(requireNotNull(event.endTime).toString(), locale, is24Hour)
    return "$startHour – $endHour"
}

internal fun CalendarEvent.inDisplayZone(displayZone: ZoneId): CalendarEvent {
    val clock = time ?: return this // All-day dates stay literal in every display zone.
    val origin = ZoneId.of(originZone)
    val start = date.atTime(clock).atZone(origin)
    val duration = elapsedMinutes ?: Duration.between(start.toInstant(),
        endDate.atTime(requireNotNull(endTime)).atZone(origin).toInstant()).toMinutes()
    val displayedStart = start.withZoneSameInstant(displayZone)
    val displayedEnd = start.toInstant().plus(Duration.ofMinutes(duration)).atZone(displayZone)
    return copy(date = displayedStart.toLocalDate(), time = displayedStart.toLocalTime(),
        endDate = displayedEnd.toLocalDate(), endTime = displayedEnd.toLocalTime(), elapsedMinutes = duration)
}

private fun invalidDateMessage(startDate: String, endDate: String): String? = when {
    runCatching { LocalDate.parse(startDate) }.isFailure -> "Check the start date"
    runCatching { LocalDate.parse(endDate) }.isFailure -> "Check the end date"
    else -> null
}

/** Called only when event validation fails; retain the editor's existing error priority. */
internal fun invalidEventMessage(title: String, startDate: String, endDate: String,
    allDay: Boolean, startHour: String): String = when {
    title.isBlank() -> "Title is required"
    !allDay && startHour.isBlank() -> "Choose an hour"
    else -> invalidDateMessage(startDate, endDate) ?: invalidEndMessage(allDay)
}

private fun invalidEndMessage(allDay: Boolean): String =
    if (allDay) "End date must not precede start" else "End must follow start; check dates and hours"

internal fun adjustedRepeatInterval(interval: String, unit: String): String =
    if (unit == "months") interval else ((interval.toIntOrNull() ?: 1)
        .coerceIn(1, if (unit == "days") 31 else 5)).toString()

/** New rules stay unbounded; existing finite bounds survive an edit. */
internal fun selectedEditorRecurrence(unit: String, interval: String, target: MonthlyTarget,
    date: LocalDate, existing: RecurrenceRule?): RecurrenceRule? {
    val choice = when (unit) {
        "none" -> null
        "months" -> validateMonthlyRecurrence(interval, target)
        else -> validateRecurrence(unit, interval, "never", "", date)
    }
    return choice?.let { selected -> existing?.let { previous ->
        selected.copy(until = previous.until, count = previous.count)
    } ?: selected }
}

internal fun editorCandidate(event: CalendarEvent, unit: String, interval: String,
    target: MonthlyTarget, existing: CalendarEvent?): CalendarEvent? {
    val rule = selectedEditorRecurrence(unit, interval, target, event.date, existing?.recurrence)
    if (unit != "none" && rule == null) return null
    return event.copy(id = existing?.id ?: 0, recurrence = rule)
}

internal fun proposedTimedEnd(date: String, hour: String, zone: String): Pair<String, String>? =
    runCatching { LocalDate.parse(date).atTime(LocalTime.parse(hour)).atZone(ZoneId.of(zone)).plusHours(1) }
        .getOrNull()?.let { it.toLocalDate().toString() to it.toLocalTime().toString() }

internal fun CalendarEvent.hasDefaultTimedEnd(): Boolean {
    val start = time ?: return false
    val proposed = date.atTime(start).atZone(ZoneId.of(originZone)).plusHours(1)
    return proposed.toLocalDate() == endDate && proposed.toLocalTime() == endTime
}

fun CalendarEvent.occursOn(day: LocalDate): Boolean =
    if (time == null) isAllDayOn(day) else isTimedOn(day)

private fun CalendarEvent.isAllDayOn(day: LocalDate): Boolean = day >= date && day <= endDate

private fun CalendarEvent.isTimedOn(day: LocalDate): Boolean = when {
    day < date || day > endDate -> false
    day == endDate -> endTime != LocalTime.MIDNIGHT
    else -> true
}

fun creationDate(view: CalendarView, selected: LocalDate, month: YearMonth, today: LocalDate): LocalDate = when (view) {
    CalendarView.Day -> selected
    CalendarView.Month -> if (YearMonth.from(today) == month) today else month.atDay(1)
    CalendarView.Week -> weekDates(selected).let { if (today in it) today else it.first() }
}

fun validateEvent(
    title: String, date: String, allDay: Boolean, time: String,
    description: String = "", zone: String = "UTC", endDateInput: String? = null, endTimeInput: String? = null,
): CalendarEvent? {
    if (title.isBlank()) return null
    val (startDate, endDate) = parseEventDates(date, endDateInput) ?: return null
    return if (allDay) {
        if (endDate >= startDate) CalendarEvent(title = title.trim(), description = description,
            date = startDate, endDate = endDate) else null
    } else validatedTimedEvent(title.trim(), description, startDate, time, zone, endDateInput, endDate, endTimeInput)
}

private fun parseEventDates(startInput: String, endInput: String?): Pair<LocalDate, LocalDate>? = try {
    val start = LocalDate.parse(startInput)
    start to (endInput?.let(LocalDate::parse) ?: start)
} catch (_: DateTimeParseException) { null }

private fun validatedTimedEvent(title: String, description: String, startDate: LocalDate, time: String,
    zone: String, endDateInput: String?, endDate: LocalDate, endTimeInput: String?): CalendarEvent? {
    val startTime = parseHour(time) ?: return null
    val start = startDate.atTime(startTime).atZone(ZoneId.of(zone))
    val end = resolveTimedEnd(start, endDateInput, endDate, endTimeInput) ?: return null
    return CalendarEvent(title = title, description = description, date = startDate, time = startTime,
        originZone = zone, endDate = end.toLocalDate(), endTime = end.toLocalTime(),
        elapsedMinutes = Duration.between(start.toInstant(), end.toInstant()).toMinutes())
}

internal data class EventResolution(val adjustedStart: LocalTime?, val adjustedEnd: LocalTime?,
    val secondFoldEnd: Boolean)

/** Preview gap/fold decisions while preserving the exact local clock values typed in the draft. */
internal fun eventResolution(date: String, time: String, endDate: String, endTime: String,
    zone: String): EventResolution? {
    val valid = validateEvent("Preview", date, false, time, zone = zone,
        endDateInput = endDate, endTimeInput = endTime) ?: return null
    val origin = ZoneId.of(zone)
    val requestedStart = LocalDate.parse(date).atTime(LocalTime.parse(time))
    val requestedEnd = LocalDate.parse(endDate).atTime(LocalTime.parse(endTime))
    val adjustedStart = if (origin.rules.getValidOffsets(requestedStart).isEmpty())
        requestedStart.atZone(origin).toLocalTime() else null
    val adjustedEnd = if (origin.rules.getValidOffsets(requestedEnd).isEmpty()) valid.endTime else null
    val possible = origin.rules.getValidOffsets(requestedEnd)
    val resolvedEnd = requestedStart.atZone(origin).toInstant().plus(Duration.ofMinutes(requireNotNull(valid.elapsedMinutes)))
    val secondFoldEnd = possible.size == 2 &&
        ZonedDateTime.ofLocal(requestedEnd, origin, possible.last()).toInstant() == resolvedEnd
    return EventResolution(adjustedStart, adjustedEnd, secondFoldEnd)
}

private fun resolveTimedEnd(start: ZonedDateTime, requestedDate: String?, endDate: LocalDate,
    requestedHour: String?): ZonedDateTime? {
    if (requestedHour == null) return start.plusHours(1)
        .takeIf { requestedDate == null || endDate == it.toLocalDate() }
    val hour = parseHour(requestedHour) ?: return null
    val chosen = endDate.atTime(hour)
    val zone = start.zone
    val offsets = zone.rules.getValidOffsets(chosen)
    val end = if (offsets.isEmpty()) chosen.atZone(zone) else offsets
        .map { ZonedDateTime.ofLocal(chosen, zone, it) }
        .sortedBy { it.toInstant() }.firstOrNull { it.toInstant().isAfter(start.toInstant()) }
    return end?.takeIf { it.toInstant().isAfter(start.toInstant()) }
}

private fun parseHour(value: String): LocalTime? = try {
    LocalTime.parse(value).takeIf { it.second == 0 && it.nano == 0 }
} catch (_: DateTimeParseException) { null }
