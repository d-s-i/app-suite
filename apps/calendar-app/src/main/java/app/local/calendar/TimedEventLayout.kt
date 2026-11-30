package app.local.calendar

import java.time.LocalDate

/** App-local view geometry; adapted from the event-chip grouping used by Proton's Apache-2.0 week-view-core. */
internal data class TimedEventBlock(
    val event: CalendarEvent, val date: LocalDate, val column: Int,
    val startMinute: Int, val durationMinutes: Int, val lane: Int, val laneCount: Int
)

private data class TimedSegment(val event: CalendarEvent, val date: LocalDate, val column: Int,
    val start: Int, val end: Int)

private fun isFoldEnd(event: CalendarEvent, date: LocalDate, start: Int, clockEnd: Int): Boolean =
    clockEnd <= start && date == event.date && date == event.endDate && (event.elapsedMinutes ?: 0) > 0

private fun segmentEnd(event: CalendarEvent, date: LocalDate, start: Int): Int {
    val clockEnd = if (date == event.endDate) requireNotNull(event.endTime).let { it.hour * 60 + it.minute } else 1440
    // The second 02:30 in a fold is later in real time despite the same wall-clock label.
    return if (isFoldEnd(event, date, start, clockEnd))
        (start.toLong() + requireNotNull(event.elapsedMinutes)).coerceAtMost(1440).toInt()
    else clockEnd
}

private fun segmentFor(event: CalendarEvent, date: LocalDate, column: Int): TimedSegment? {
    val time = event.time ?: return null
    if (!event.occursOn(date)) return null
    val start = if (date == event.date) time.hour * 60 + time.minute else 0
    val end = segmentEnd(event, date, start)
    return if (end > start) TimedSegment(event, date, column, start, end) else null
}

private fun segmentsForDate(events: List<CalendarEvent>, date: LocalDate, column: Int): List<TimedSegment> =
    events.mapNotNull { segmentFor(it, date, column) }
        .sortedWith(compareBy({ it.start }, { it.end }, { it.event.id }))

private fun addOverlappingGroup(group: List<TimedSegment>, result: MutableList<TimedEventBlock>) {
    if (group.isEmpty()) return
    val laneEnds = mutableListOf<Int>()
    val lanes = group.map { segment ->
        val free = laneEnds.indexOfFirst { it <= segment.start }
        val lane = if (free >= 0) free else laneEnds.size
        if (free >= 0) laneEnds[free] = segment.end else laneEnds.add(segment.end)
        lane
    }
    group.forEachIndexed { index, segment ->
        result += TimedEventBlock(segment.event, segment.date, segment.column, segment.start,
            segment.end - segment.start, lanes[index], laneEnds.size)
    }
}

internal fun timedEventBlocks(events: List<CalendarEvent>, dates: List<LocalDate>): List<TimedEventBlock> {
    val result = mutableListOf<TimedEventBlock>()
    for ((column, date) in dates.withIndex()) {
        val group = mutableListOf<TimedSegment>()
        var groupEnd = 0
        for (segment in segmentsForDate(events, date, column)) {
            if (group.isNotEmpty() && segment.start >= groupEnd) {
                addOverlappingGroup(group, result)
                group.clear()
            }
            group += segment
            groupEnd = maxOf(groupEnd, segment.end)
        }
        addOverlappingGroup(group, result)
    }
    return result
}
