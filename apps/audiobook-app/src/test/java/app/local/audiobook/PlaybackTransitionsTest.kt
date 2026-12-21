package app.local.audiobook

import org.junit.Assert.*
import org.junit.Test

class PlaybackTransitionsTest {
    private val book = AudioBook("book", "Atlas", "Alice", null, 65_000,
        listOf(AudioTrack("01", "file:01", 20_000), AudioTrack("02", "file:02", 30_000),
            AudioTrack("03", "file:03", 15_000)), folder = true, position = 24_000)

    @Test fun openingSelectsOnlyTheRequestedAvailableBookAndRestartsAnEndedBook() {
        assertNull(PlaybackTransitions.opening(listOf(book), "other"))
        assertNull(PlaybackTransitions.opening(listOf(book.copy(missing = true)), book.id))
        assertEquals(PlaybackTransitions.Opening(book, 24_000), PlaybackTransitions.opening(listOf(book), book.id))
        val finished = book.copy(position = book.duration)
        assertEquals(PlaybackTransitions.Opening(finished, 0), PlaybackTransitions.opening(listOf(finished), book.id))
    }

    @Test fun trackEndAdvancesToTheNextBookOffsetOrCompletesTheFinalTrack() {
        assertEquals(PlaybackTransitions.TrackCompletion.NoActiveBook, PlaybackTransitions.trackCompleted(null, 0))
        assertEquals(PlaybackTransitions.TrackCompletion.Advance(20_000), PlaybackTransitions.trackCompleted(book, 0))
        assertEquals(PlaybackTransitions.TrackCompletion.Advance(50_000), PlaybackTransitions.trackCompleted(book, 1))
        assertEquals(PlaybackTransitions.TrackCompletion.CompleteBook, PlaybackTransitions.trackCompleted(book, 2))
    }

    @Test fun terminalSeekPausesAndOtherSeeksKeepTheCurrentPlayingState() {
        assertEquals(PlaybackTransitions.AfterSeek.Pause, PlaybackTransitions.afterSeek(true, true))
        assertEquals(PlaybackTransitions.AfterSeek.Pause, PlaybackTransitions.afterSeek(true, false))
        assertEquals(PlaybackTransitions.AfterSeek.Continue, PlaybackTransitions.afterSeek(false, true))
        assertEquals(PlaybackTransitions.AfterSeek.StayPaused, PlaybackTransitions.afterSeek(false, false))
    }
}
