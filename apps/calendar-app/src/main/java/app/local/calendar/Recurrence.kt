package app.local.calendar

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.min

/** The requested target is never rewritten when an individual month lacks that date or fifth weekday. */
data class MonthlyTarget(val dayOfMonth: Int? = null, val ordinal: Int? = null, val weekday: DayOfWeek? = null) {
    init {
        require((dayOfMonth != null) != (ordinal != null || weekday != null))
        require(if (dayOfMonth != null) dayOfMonth in 1..31 else ordinal in listOf(1, 2, 3, 4, 5, -1) && weekday != null)
    }

    fun inMonth(month: YearMonth): LocalDate {
        if (dayOfMonth != null) return month.atDay(min(dayOfMonth, month.lengthOfMonth()))
        val day = requireNotNull(weekday)
        val last = month.atEndOfMonth().with(TemporalAdjusters.previousOrSame(day))
        if (ordinal == -1) return last
        val requested = month.atDay(1).with(TemporalAdjusters.nextOrSame(day)).plusWeeks(requireNotNull(ordinal) - 1L)
        return if (YearMonth.from(requested) == month) requested else last
    }

    fun label(): String = dayOfMonth?.let { "day $it" } ?: run {
        val rank = if (ordinal == -1) "last" else listOf("first", "second", "third", "fourth", "fifth")[requireNotNull(ordinal) - 1]
        "$rank ${requireNotNull(weekday).name.lowercase().replaceFirstChar(Char::uppercaseChar)}"
    }
}

/** Nominal rules are generated only in the requested calendar window. */
enum class RecurrenceUnit { Days, Weeks, Months }

data class RecurrenceRule(val unit: RecurrenceUnit, val interval: Int, val until: LocalDate? = null,
    val count: Int? = null, val monthTarget: MonthlyTarget? = null) {
    init {
        require(interval > 0 && (count == null || count > 0))
        require(until == null || count == null)
        require((unit == RecurrenceUnit.Months) == (monthTarget != null))
    }

    fun label(): String = when (unit) {
        RecurrenceUnit.Days -> dayLabel()
        RecurrenceUnit.Weeks -> weekLabel()
        RecurrenceUnit.Months -> monthLabel()
    }

    private fun dayLabel() = if (interval == 1) "Every day" else "Every $interval days"
    private fun weekLabel() = if (interval == 1) "Every week" else "Every $interval weeks"
    private fun monthLabel(): String {
        val frequency = if (interval == 1) "month" else "$interval months"
        val target = requireNotNull(monthTarget)
        val choice = if (target.dayOfMonth != null) target.label() else "the ${target.label()}"
        return "Every $frequency on $choice"
    }
    fun endingLabel(): String = when {
        count != null -> "After $count occurrences"
        until != null -> "Until $until"
        else -> "Never"
    }
}

fun validateMonthlyRecurrence(intervalInput: String, target: MonthlyTarget?): RecurrenceRule? =
    intervalInput.toIntOrNull()?.takeIf { it > 0 }?.let { interval ->
        target?.let { RecurrenceRule(RecurrenceUnit.Months, interval, monthTarget = it) }
    }

fun validateRecurrence(unit: String, intervalInput: String, ending: String, endingInput: String, first: LocalDate): RecurrenceRule? {
    val parsedUnit = when (unit) {
        "days" -> RecurrenceUnit.Days
        "weeks" -> RecurrenceUnit.Weeks
        else -> return null
    }
    val interval = intervalInput.toIntOrNull()?.takeIf { it > 0 } ?: return null
    return recurrenceWithEnding(parsedUnit, interval, ending, endingInput, first)
}

private fun recurrenceWithEnding(unit: RecurrenceUnit, interval: Int, ending: String, input: String,
    first: LocalDate): RecurrenceRule? = when (ending) {
    "never" -> RecurrenceRule(unit, interval)
    "date" -> runCatching { LocalDate.parse(input) }.getOrNull()?.takeIf { it >= first }
        ?.let { RecurrenceRule(unit, interval, until = it) }
    "count" -> input.toIntOrNull()?.takeIf { it > 0 }?.let { RecurrenceRule(unit, interval, count = it) }
    else -> null
}

private fun CalendarEvent.detailsAt(nominal: LocalDate): CalendarEvent? =
    if (recurrence == null) this else inheritedOccurrence(nominal)?.let { inherited ->
        occurrenceEdits[nominal]?.applyTo(inherited) ?: inherited
    }

/** Re-project an already open sheet from its saved series, not from stale screen coordinates. */
internal fun detailsForDisplay(events: List<CalendarEvent>, current: CalendarEvent, zone: ZoneId): CalendarEvent {
    val root = events.singleOrNull { it.id == current.id }
    return (root?.detailsAt(current.nominalDate ?: root.date) ?: current).inDisplayZone(zone)
}

/** Query origin dates around the display window before converting instants, including a date-line crossing. */
fun eventsForDisplay(events: List<CalendarEvent>, start: LocalDate, end: LocalDate, zone: ZoneId): List<CalendarEvent> {
    if (end < start) return emptyList()
    return events.flatMap { it.occurrencesIn(start.minusDays(2), end.plusDays(2)) }
        .map { it.inDisplayZone(zone) }.filter { it.isVisibleIn(start, end) }
        .sortedWith(compareBy({ it.date }, { it.time ?: java.time.LocalTime.MIN }, { it.id }))
}

private fun CalendarEvent.movedNominalOccurrences(baseTemplate: CalendarEvent, segment: SeriesRevision,
    lastNominal: LocalDate, base: List<CalendarEvent>): List<CalendarEvent> =
    occurrenceEdits.keys.asSequence().filter { nominal ->
        nominal in segment.from..lastNominal && nominal !in cancelledDates &&
            base.none { it.nominalDate == nominal }
    }.mapNotNull { nominal -> baseTemplate.unmodifiedOccurrencesIn(nominal, nominal)
        .singleOrNull { it.nominalDate == nominal } }.toList()

private fun CalendarEvent.visibleSegment(segment: SeriesRevision, lastNominal: LocalDate,
    windowStart: LocalDate, windowEnd: LocalDate): List<CalendarEvent> {
    val segmentEnd = minOf(windowEnd, lastNominal)
    if (segmentEnd < segment.from) return emptyList()
    val template = segment.template.copy(id = id, reminders = reminders, futureRevisions = emptyList(), occurrenceEdits = emptyMap(),
        cancelledDates = cancelledDates)
    val base = template.unmodifiedOccurrencesIn(windowStart, segmentEnd)
        .filter { it.nominalDate != null && it.nominalDate >= segment.from }
    return (base + movedNominalOccurrences(template, segment, lastNominal, base)).map { occurrence ->
        occurrenceEdits[requireNotNull(occurrence.nominalDate)]?.applyTo(occurrence) ?: occurrence
    }.filter { it.isVisibleIn(windowStart, windowEnd) }
}

/** Include positions moved into the visible window without extending an unbounded rule. */
fun CalendarEvent.occurrencesIn(windowStart: LocalDate, windowEnd: LocalDate): List<CalendarEvent> {
    if (windowEnd < windowStart) return emptyList()
    if (recurrence == null) return unmodifiedOccurrencesIn(windowStart, windowEnd)
    val revisions = futureRevisions.sortedBy { it.from }
    val templates = listOf(SeriesRevision(firstOccurrenceDate(), this)) + revisions
    return templates.flatMapIndexed { index, segment ->
        visibleSegment(segment, revisions.getOrNull(index)?.from?.minusDays(1) ?: LocalDate.MAX,
            windowStart, windowEnd)
    }.sortedWith(compareBy({ it.date }, { it.time ?: java.time.LocalTime.MIN }, { it.id }))
}

private fun firstPosition(firstRelevant: LocalDate, first: LocalDate, rule: RecurrenceRule, days: Long): Long = when {
    firstRelevant <= first -> 0L
    rule.unit == RecurrenceUnit.Months ->
        (ChronoUnit.MONTHS.between(YearMonth.from(first), YearMonth.from(firstRelevant)) / rule.interval).coerceAtLeast(0L)
    else -> (ChronoUnit.DAYS.between(first, firstRelevant) + days - 1) / days
}

private fun nominalAt(first: LocalDate, rule: RecurrenceRule, position: Long, days: Long): LocalDate =
    if (rule.unit == RecurrenceUnit.Months)
        requireNotNull(rule.monthTarget).inMonth(YearMonth.from(first).plusMonths(position * rule.interval))
    else first.plusDays(position * days)

private fun CalendarEvent.savedDuration(origin: ZoneId): Duration? = time?.let { start ->
    elapsedMinutes?.let(Duration::ofMinutes) ?: Duration.between(date.atTime(start).atZone(origin).toInstant(),
        endDate.atTime(requireNotNull(endTime)).atZone(origin).toInstant())
}

private fun withinVisibleNominalWindow(nominal: LocalDate, windowEnd: LocalDate, until: LocalDate?): Boolean =
    nominal <= windowEnd && (until == null || nominal <= until)

private fun hasScheduledPosition(rule: RecurrenceRule, position: Long): Boolean =
    rule.count == null || position < rule.count

private fun CalendarEvent.isAvailableOccurrence(nominal: LocalDate, occurrence: CalendarEvent,
    windowStart: LocalDate, windowEnd: LocalDate): Boolean =
    nominal !in cancelledDates && occurrence.isVisibleIn(windowStart, windowEnd)

private fun CalendarEvent.occurrenceAt(nominal: LocalDate, span: Long, origin: ZoneId,
    duration: Duration?): CalendarEvent {
    if (time == null) return copy(date = nominal, endDate = nominal.plusDays(span), nominalDate = nominal)
    val start = nominal.atTime(time).atZone(origin)
    val end = start.plus(requireNotNull(duration))
    return copy(date = nominal, endDate = end.toLocalDate(), endTime = end.toLocalTime(), nominalDate = nominal)
}

/** Only generate positions whose displayed dates could intersect this finite window. */
internal fun CalendarEvent.unmodifiedOccurrencesIn(windowStart: LocalDate, windowEnd: LocalDate): List<CalendarEvent> {
    if (windowEnd < windowStart) return emptyList()
    val rule = recurrence ?: return if (isVisibleIn(windowStart, windowEnd)) listOf(this) else emptyList()
    return recurringOccurrences(windowStart, windowEnd, rule)
}

private fun CalendarEvent.recurringOccurrences(windowStart: LocalDate, windowEnd: LocalDate,
    rule: RecurrenceRule): List<CalendarEvent> {
    val span = ChronoUnit.DAYS.between(date, endDate).coerceAtLeast(0L)
    val firstRelevant = windowStart.minusDays(span)
    val first = firstOccurrenceDate()
    val days = rule.interval.toLong() * if (rule.unit == RecurrenceUnit.Weeks) 7L else 1L
    var position = firstPosition(firstRelevant, first, rule, days)
    val origin = ZoneId.of(originZone)
    val duration = savedDuration(origin)
    return buildList {
        while (hasScheduledPosition(rule, position)) {
            val nominalDate = nominalAt(first, rule, position, days)
            if (!withinVisibleNominalWindow(nominalDate, windowEnd, rule.until)) break
            val occurrence = occurrenceAt(nominalDate, span, origin, duration)
            if (isAvailableOccurrence(nominalDate, occurrence, windowStart, windowEnd)) add(occurrence)
            position++
        }
    }
}

fun CalendarEvent.firstOccurrenceDate(): LocalDate {
    val rule = recurrence ?: return date
    if (rule.unit != RecurrenceUnit.Months) return date
    val requested = requireNotNull(rule.monthTarget)
    val thisMonth = YearMonth.from(date)
    val candidate = requested.inMonth(thisMonth)
    return if (candidate >= date) candidate else requested.inMonth(thisMonth.plusMonths(1))
}

private fun CalendarEvent.isVisibleIn(start: LocalDate, end: LocalDate): Boolean {
    var day = start
    while (day <= end) {
        if (occursOn(day)) return true
        day = day.plusDays(1)
    }
    return false
}
