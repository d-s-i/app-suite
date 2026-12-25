package app.local.music

internal enum class PlaybackMode(val label: String) {
    NEXT("Jouer le titre suivant"),
    REPEAT_QUEUE("Répéter la file d’attente"),
    REPEAT_TRACK("Répéter la même chanson");

    fun cycle(): PlaybackMode = when (this) {
        NEXT -> REPEAT_QUEUE
        REPEAT_QUEUE -> REPEAT_TRACK
        REPEAT_TRACK -> NEXT
    }
}

internal class PlaybackOrder<T>(private val key: (T) -> Any? = { it },
    private val choose: (List<T>) -> T? = { it.randomOrNull() }) {
    private var libraryAnchor: T? = null
    private val played = java.util.ArrayDeque<Pair<T, T?>>()
    private val forward = java.util.ArrayDeque<Pair<T, T?>>()

    fun select(track: T) {
        libraryAnchor = track
        played.clear()
        forward.clear()
    }

    fun previous(current: T, library: List<T>, positionMs: Long, shuffle: Boolean): T {
        if (positionMs >= 3_000) return current
        val prior = played.pollLast() ?: previousInLibrary(library, shuffle) ?: return current
        forward.addLast(current to libraryAnchor)
        libraryAnchor = prior.second
        return prior.first
    }

    fun after(current: T, library: List<T>, queue: ManualQueue<T>, mode: PlaybackMode, shuffle: Boolean,
        manual: Boolean = false): T? {
        if (mode == PlaybackMode.REPEAT_TRACK && !manual) return current
        val prior = current to libraryAnchor
        val next = nextTrack(current, library, queue, mode, shuffle)
        if (next != null && key(next) != key(current)) rememberPlayed(prior)
        return next
    }

    private fun previousInLibrary(library: List<T>, shuffle: Boolean): Pair<T, T>? {
        if (shuffle) return null
        return library.getOrNull(anchorIndex(library) - 1)?.let { it to it }
    }

    private fun nextTrack(current: T, library: List<T>, queue: ManualQueue<T>, mode: PlaybackMode, shuffle: Boolean): T? {
        forward.pollLast()?.let { (track, anchor) ->
            libraryAnchor = anchor
            return track
        }
        queue.takeFirst(repeat = mode == PlaybackMode.REPEAT_QUEUE)?.let { return it.track }
        return nextInLibrary(current, library, shuffle)
    }

    private fun nextInLibrary(current: T, library: List<T>, shuffle: Boolean): T? {
        val next = if (shuffle) choose(shuffleCandidates(current, library))
            else library.getOrNull(anchorIndex(library) + 1)
        if (next != null) libraryAnchor = next
        return next
    }

    private fun anchorIndex(library: List<T>): Int {
        val anchor = libraryAnchor ?: return -1
        return library.indexOfFirst { key(it) == key(anchor) }
    }

    private fun shuffleCandidates(current: T, library: List<T>): List<T> =
        if (library.size > 1) library.filterNot { key(it) == key(current) } else library

    private fun rememberPlayed(prior: Pair<T, T?>) {
        if (played.size == 100) played.removeFirst()
        played.addLast(prior)
    }
}
