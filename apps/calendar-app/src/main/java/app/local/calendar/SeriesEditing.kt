package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class EditScope { ThisOccurrence, ThisAndFuture, WholeSeries }

private fun structuralSeriesChange(original: CalendarEvent, edited: CalendarEvent): Boolean =
    edited.date != original.date || edited.time != original.time ||
        edited.endDate != original.endDate || edited.endTime != original.endTime ||
        edited.recurrence != original.recurrence

private fun hasAffectedExceptions(root: CalendarEvent, scope: EditScope, boundary: LocalDate): Boolean =
    root.occurrenceEdits.keys.any { scope == EditScope.WholeSeries || it >= boundary } ||
        root.cancelledDates.any { scope == EditScope.WholeSeries || it >= boundary }

private fun canResetSeries(root: CalendarEvent?, original: CalendarEvent?, scope: EditScope?): Boolean =
    root != null && original != null && scope != null && scope != EditScope.ThisOccurrence

internal fun seriesResetRequired(root: CalendarEvent?, original: CalendarEvent?, edited: CalendarEvent,
    scope: EditScope?): Boolean {
    if (!canResetSeries(root, original, scope)) return false
    val before = requireNotNull(original)
    return structuralSeriesChange(before, edited) &&
        hasAffectedExceptions(requireNotNull(root), requireNotNull(scope), before.nominalDate ?: before.date)
}

data class SeriesRevision(val from: LocalDate, val template: CalendarEvent)

data class OccurrenceEdit(
    val title: String? = null, val description: String? = null,
    val date: LocalDate? = null, val time: LocalTime? = null,
    val endDate: LocalDate? = null, val endTime: LocalTime? = null,
    val elapsedMinutes: Long? = null,
) {
    fun applyTo(base: CalendarEvent): CalendarEvent {
        val inheritedText = base.copy(title = title ?: base.title, description = description ?: base.description)
        return if (date == null) inheritedText else inheritedText.copy(
            date = date, time = time, endDate = requireNotNull(endDate),
            endTime = endTime, elapsedMinutes = elapsedMinutes)
    }
}

/** The series editor starts from inherited values, never from a local override of the tapped position. */
fun CalendarEvent.inheritedOccurrence(nominal: LocalDate): CalendarEvent? =
    copy(occurrenceEdits = emptyMap(), cancelledDates = emptySet()).occurrencesIn(nominal, nominal)
        .singleOrNull { it.nominalDate == nominal }

private fun changedOccurrenceTiming(base: CalendarEvent, edited: CalendarEvent): Boolean =
    edited.date != base.date || edited.time != base.time ||
        edited.endDate != base.endDate || edited.endTime != base.endTime

/** Store only fields different from the inherited nominal position, not a detached copy of the series. */
fun CalendarEvent.withOccurrenceEdit(nominal: LocalDate, edited: CalendarEvent): CalendarEvent {
    require(recurrence != null && nominal !in cancelledDates)
    val base = copy(occurrenceEdits = emptyMap()).unmodifiedOccurrencesIn(nominal, nominal)
        .singleOrNull { it.nominalDate == nominal } ?: error("No scheduled position on $nominal")
    val temporal = changedOccurrenceTiming(base, edited)
    val change = OccurrenceEdit(
        title = edited.title.takeIf { it != base.title },
        description = edited.description.takeIf { it != base.description },
        date = edited.date.takeIf { temporal }, time = edited.time.takeIf { temporal },
        endDate = edited.endDate.takeIf { temporal }, endTime = edited.endTime.takeIf { temporal },
        elapsedMinutes = edited.elapsedMinutes.takeIf { temporal },
    )
    return copy(occurrenceEdits = occurrenceEdits + (nominal to change))
}

private class SeriesEditChanges(val base: CalendarEvent, val edited: CalendarEvent) {
    private val changedTitle = edited.title != base.title
    private val changedDescription = edited.description != base.description
    private val changedDate = edited.date != base.date
    private val changedTime = edited.time != base.time
    private val changedEndDate = edited.endDate != base.endDate
    private val changedEndTime = edited.endTime != base.endTime
    private val changedRule = edited.recurrence != base.recurrence
    val structural = changedDate || changedTime || changedEndDate || changedEndTime || changedRule

    private fun changedDuration() = changedDate || changedTime || changedEndDate || changedEndTime

    private fun adjustedEndDate(targetDate: LocalDate): LocalDate {
        val newStart = if (changedDate) edited.date else targetDate
        val useEditedRange = changedEndDate || changedDate
        return newStart.plusDays(ChronoUnit.DAYS.between(
            if (useEditedRange) edited.date else base.date,
            if (useEditedRange) edited.endDate else base.endDate))
    }

    private fun applyText(template: CalendarEvent) = template.copy(
        title = if (changedTitle) edited.title else template.title,
        description = if (changedDescription) edited.description else template.description,
    )

    private fun applyTiming(template: CalendarEvent, targetDate: LocalDate) = template.copy(
        date = if (changedDate) edited.date else targetDate,
        time = if (changedTime) edited.time else template.time,
        endDate = adjustedEndDate(targetDate),
        endTime = if (changedEndTime) edited.endTime else template.endTime,
        elapsedMinutes = if (changedDuration()) edited.elapsedMinutes else template.elapsedMinutes,
    )

    fun applyTo(template: CalendarEvent, targetDate: LocalDate): CalendarEvent {
        val adjusted = applyTiming(applyText(template), targetDate)
        return adjusted.copy(recurrence = if (changedRule) edited.recurrence else template.recurrence,
            futureRevisions = emptyList(), occurrenceEdits = emptyMap(), cancelledDates = emptySet(), nominalDate = null)
    }
}

private fun CalendarEvent.editWholeSeries(changes: SeriesEditChanges): CalendarEvent {
    // An unchanged original start stays the anchor even when opened from a later occurrence.
    val root = changes.applyTo(this, date).copy(
        occurrenceEdits = if (changes.structural) emptyMap() else occurrenceEdits,
        cancelledDates = if (changes.structural) emptySet() else cancelledDates)
    return root.copy(futureRevisions = if (changes.structural) emptyList() else futureRevisions.map {
        it.copy(template = changes.applyTo(it.template, it.from))
    })
}

private fun adjustedLegacyCount(template: CalendarEvent, nominal: LocalDate, next: CalendarEvent): CalendarEvent {
    val previous = template.recurrence
    if (previous?.count == null || next.recurrence == null) return next
    val first = template.firstOccurrenceDate()
    val consumed = if (previous.unit == RecurrenceUnit.Months)
        ChronoUnit.MONTHS.between(YearMonth.from(first), YearMonth.from(nominal)) / previous.interval
    else ChronoUnit.DAYS.between(first, nominal) /
        (previous.interval.toLong() * if (previous.unit == RecurrenceUnit.Weeks) 7L else 1L)
    return next.copy(recurrence = next.recurrence.copy(count = (previous.count - consumed.toInt()).coerceAtLeast(1)))
}

private fun CalendarEvent.editFutureSeries(nominal: LocalDate, template: CalendarEvent,
    changes: SeriesEditChanges): CalendarEvent {
    val next = changes.applyTo(template, nominal).copy(id = id)
    val revision = adjustedLegacyCount(template, nominal, next)
    return copy(futureRevisions = futureRevisions.filter { it.from < nominal } + SeriesRevision(nominal, revision),
        occurrenceEdits = if (changes.structural) occurrenceEdits.filterKeys { it < nominal } else occurrenceEdits,
        cancelledDates = if (changes.structural) cancelledDates.filterTo(mutableSetOf()) { it < nominal } else cancelledDates)
}

/** Whole-series and future edits share one logical ID; the nominal boundary selects each rule. */
fun CalendarEvent.withSeriesEdit(nominal: LocalDate, edited: CalendarEvent, scope: EditScope): CalendarEvent {
    require(recurrence != null && scope != EditScope.ThisOccurrence)
    val template = (futureRevisions.lastOrNull { it.from <= nominal }?.template ?: this)
        .copy(futureRevisions = emptyList(), occurrenceEdits = emptyMap(), cancelledDates = emptySet())
    val base = template.unmodifiedOccurrencesIn(nominal, nominal).singleOrNull { it.nominalDate == nominal }
        ?: error("No scheduled position on $nominal")
    val changes = SeriesEditChanges(base, edited)
    return if (scope == EditScope.WholeSeries) editWholeSeries(changes)
        else editFutureSeries(nominal, template, changes)
}
