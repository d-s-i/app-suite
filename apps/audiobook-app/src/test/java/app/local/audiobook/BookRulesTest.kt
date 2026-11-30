package app.local.audiobook

import org.junit.Assert.*
import org.junit.Test

class BookRulesTest {
    @Test fun folderTracksAreSortedAndOnlyDirectAudio() {
        assertEquals(listOf("01.mp3", "02.m4a", "03.MP3"), folderTracks(listOf(
            TrackCandidate("03.MP3", false), TrackCandidate("04.mp3", true),
            TrackCandidate("cover.txt", false), TrackCandidate("02.m4a", false),
            TrackCandidate("01.mp3", false)
        )).map { it.name })
    }

    @Test fun fallbackMetadataAndDuration() {
        assertEquals("Voyage.m4a", displayTitle(null, "Voyage.m4a"))
        assertEquals("Atlas", displayTitle("Atlas", "Atlas.mp3"))
        assertEquals("Auteur inconnu", displayAuthor(null))
        assertEquals("02:00:00", formatDuration(7_200_000))
    }

    @Test fun chapterLabelFollowsSavedPosition() {
        val durations = listOf(88_000L, 99_000L)
        assertEquals(0, chapterAt(durations, 0))
        assertEquals(0, chapterAt(durations, 87_999))
        assertEquals(1, chapterAt(durations, 88_000))
        assertEquals(1, chapterAt(durations, 187_000))
    }

    @Test fun positionsAreBoundedAndSpeedsAreExact() {
        assertEquals(0L, seekBy(5_000, -15_000, 60_000))
        assertEquals(60_000L, seekBy(59_000, 15_000, 60_000))
        assertEquals(75_000L, seekBy(60_000, 15_000, 120_000))
        assertEquals(listOf(.25f, .5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f), SPEEDS)
    }
}
