package app.local.audiobook

/** Playback choices over book/session values. The service applies them in platform callback order. */
internal object PlaybackTransitions {
    data class Opening(val book: AudioBook, val startMs: Long)

    fun opening(books: List<AudioBook>, requestedId: String): Opening? =
        books.firstOrNull { it.id == requestedId && !it.missing }?.let {
            Opening(it, resumePosition(it.position, it.duration))
        }

    sealed interface TrackCompletion {
        data object NoActiveBook : TrackCompletion
        data class Advance(val startMs: Long) : TrackCompletion
        data object CompleteBook : TrackCompletion
    }

    fun trackCompleted(book: AudioBook?, trackIndex: Int): TrackCompletion = when {
        book == null -> TrackCompletion.NoActiveBook
        trackIndex < book.tracks.lastIndex -> TrackCompletion.Advance(trackStartMs(book, trackIndex + 1))
        else -> TrackCompletion.CompleteBook
    }

    enum class AfterSeek { Pause, Continue, StayPaused }

    fun afterSeek(atEnd: Boolean, wasPlaying: Boolean): AfterSeek = when {
        atEnd -> AfterSeek.Pause
        wasPlaying -> AfterSeek.Continue
        else -> AfterSeek.StayPaused
    }
}
