package app.local.music

import android.net.Uri
import org.junit.Assert.*
import org.junit.Test

class LibraryPlaybackTest {
    private val first = Track("A", Uri.parse("content://test/a"))
    private val second = Track("B", Uri.parse("content://test/b"))
    private val tracks = listOf(first, second)

    @Test fun startsInLibraryOrderOrSelectsFromTheLibraryWhenShuffled() {
        val selected = mutableListOf<Track>()
        val unexpectedToggle = { throw AssertionError("No selection to toggle") }
        playFromLibrary(tracks, null, false, false, { selected.add(it) }, unexpectedToggle)
        assertEquals(listOf(first), selected)
        playFromLibrary(tracks, null, false, true, { selected.add(it) }, unexpectedToggle)
        assertEquals(2, selected.size)
        assertTrue(selected.last() in tracks)
    }

    @Test fun existingSelectionTogglesOnlyOnceReady() {
        var toggles = 0
        val unexpectedSelection: (Track) -> Unit = { throw AssertionError("Unexpected selection: $it") }
        playFromLibrary(tracks, second, false, false, unexpectedSelection) { toggles++ }
        assertEquals(0, toggles)
        playFromLibrary(tracks, second, true, false, unexpectedSelection) { toggles++ }
        assertEquals(1, toggles)
    }
}
