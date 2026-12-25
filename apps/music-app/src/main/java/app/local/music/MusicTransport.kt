package app.local.music

internal sealed interface TransportCommand<out T> {
    data class Load<T>(val track: T) : TransportCommand<T>
    data object Restart : TransportCommand<Nothing>
    data object Play : TransportCommand<Nothing>
    data object Pause : TransportCommand<Nothing>
    data object None : TransportCommand<Nothing>
}

/** App-local playback decisions. The player supplies observations and applies commands. */
internal class MusicTransport<T>(private val key: (T) -> Any? = { it }) {
    private val order = PlaybackOrder(key)
    private val queue = ManualQueue<T>()
    val entries: List<QueueEntry<T>> get() = queue.entries

    fun enqueue(track: T) = queue.add(track)

    fun move(id: Int, rows: Int) = queue.move(id, rows)

    fun select(track: T, current: T?, ready: Boolean, playing: Boolean, ended: Boolean): TransportCommand<T> {
        order.select(track)
        return when {
            current == null || key(track) != key(current) -> TransportCommand.Load(track)
            ready && !playing -> toggle(playing = false, ended = ended)
            else -> TransportCommand.None
        }
    }

    fun toggle(playing: Boolean, ended: Boolean): TransportCommand<T> = when {
        playing -> TransportCommand.Pause
        ended -> TransportCommand.Restart
        else -> TransportCommand.Play
    }

    fun advance(current: T?, ready: Boolean, library: List<T>, mode: PlaybackMode, shuffle: Boolean,
        manual: Boolean): TransportCommand<T> {
        if (!ready || current == null) return TransportCommand.None
        return switch(current, order.after(current, library, queue, mode, shuffle, manual))
    }

    fun previous(current: T?, ready: Boolean, library: List<T>, position: Long, shuffle: Boolean): TransportCommand<T> {
        if (!ready || current == null) return TransportCommand.None
        return switch(current, order.previous(current, library, position, shuffle))
    }

    private fun switch(current: T, next: T?): TransportCommand<T> = when {
        next == null -> TransportCommand.None
        key(next) == key(current) -> TransportCommand.Restart
        else -> TransportCommand.Load(next)
    }
}
