package app.local.music

internal data class QueueEntry<T>(val id: Int, val track: T)

internal class ManualQueue<T> {
    private var nextId = 0
    var entries: List<QueueEntry<T>> = emptyList()
        private set

    fun add(track: T) {
        entries = entries + QueueEntry(nextId++, track)
    }

    fun takeFirst(repeat: Boolean): QueueEntry<T>? {
        val first = entries.firstOrNull() ?: return null
        val rest = entries.drop(1)
        entries = if (repeat) rest + first else rest
        return first
    }

    fun move(id: Int, rows: Int) {
        val index = entries.indexOfFirst { it.id == id }
        if (index < 0 || rows == 0) return
        val destination = (index.toLong() + rows).coerceIn(0, entries.lastIndex.toLong()).toInt()
        if (index == destination) return
        entries = entries.toMutableList().apply { add(destination, removeAt(index)) }
    }
}
