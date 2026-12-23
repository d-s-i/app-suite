package app.local.music

import kotlin.math.roundToInt

internal data class QueueDrag(val id: Int, val offset: Float = 0f) {
    fun shift(entryId: Int, delta: Float): QueueDrag = if (entryId == id) copy(offset = offset + delta) else this

    fun <T> drop(entries: List<QueueEntry<T>>, rowPixels: Float): Int? {
        val origin = entries.indexOfFirst { it.id == id }
        if (origin < 0) return null
        return queueDragTarget(origin, entries.lastIndex, offset / rowPixels) - origin
    }

    fun rowOffset(index: Int, origin: Int, lastIndex: Int, rowPixels: Float): Float = when {
        origin < 0 -> 0f
        index == origin -> offset.coerceIn(-index * rowPixels, (lastIndex - index) * rowPixels)
        else -> queueDragNeighborOffset(index, origin, queueDragTarget(origin, lastIndex, offset / rowPixels)) * rowPixels
    }
}

internal fun queueDragTarget(index: Int, lastIndex: Int, displacementInRows: Float): Int =
    (index + displacementInRows.roundToInt()).coerceIn(0, lastIndex)

internal fun queueDragNeighborOffset(index: Int, source: Int, target: Int): Int = when {
    index > source && index <= target -> -1
    index < source && index >= target -> 1
    else -> 0
}
