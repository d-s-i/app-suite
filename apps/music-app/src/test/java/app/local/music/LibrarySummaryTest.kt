package app.local.music

import org.junit.Assert.assertEquals
import org.junit.Test

class LibrarySummaryTest {
    @Test fun showsTrackCountAndTotalDuration() {
        assertEquals("0 morceaux · 0 s", librarySummary(0, 0))
        assertEquals("1 morceau · 42 s", librarySummary(1, 42_000))
        assertEquals("3 morceaux · 4 min", librarySummary(3, 245_000))
        assertEquals("21 morceaux · 1 h 5 min", librarySummary(21, 3_900_000))
    }
}
