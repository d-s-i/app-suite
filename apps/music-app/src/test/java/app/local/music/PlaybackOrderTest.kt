package app.local.music

import org.junit.Assert.*
import org.junit.Test

class PlaybackOrderTest {
    private val library = listOf("A", "B", "C", "D")
    private val order = PlaybackOrder<String> { it.last() }
    private val queue = ManualQueue<String>()

    @Test fun queuedTracksDoNotChangeLibraryAnchor() {
        order.select("A")
        queue.add("D")
        queue.add("C")
        assertEquals("D", next("A"))
        assertEquals("C", next("D"))
        assertEquals("B", next("C"))
        assertTrue(queue.entries.isEmpty())
    }

    @Test fun shuffleOnlyChoosesAfterQueueIsEmpty() {
        order.select("D")
        queue.add("B")
        assertEquals("B", next("D", shuffle = true))
        assertEquals("D", next("B", shuffle = true))
        assertNull(next("D"))
        assertTrue(queue.entries.isEmpty())
    }

    @Test fun turningRepeatOffConsumesTheReorderedQueueWithoutLoopingIt() {
        order.select("A")
        queue.add("C")
        queue.add("B")
        queue.move(queue.entries.last().id, -1)
        assertEquals("A", next("A", PlaybackMode.REPEAT_TRACK))
        val normal = PlaybackMode.REPEAT_TRACK.toggleRepeat()
        assertEquals("B", next("A", normal))
        assertEquals("C", next("B", normal))
        assertTrue(queue.entries.isEmpty())
    }

    @Test fun repeatingSongDoesNotConsumeQueue() {
        queue.add("B")
        assertEquals("A", next("A", PlaybackMode.REPEAT_TRACK, shuffle = true))
        assertEquals("B", queue.entries.single().track)
        assertEquals("B", next("A"))
        assertTrue(queue.entries.isEmpty())
    }

    @Test fun explicitNextSkipsRepeatTrackAndPreviousRestoresPlaybackHistory() {
        order.select("A")
        queue.add("D")
        queue.add("C")
        assertEquals("D", order.after("A", library, queue, PlaybackMode.REPEAT_TRACK, false, manual = true))
        assertEquals("D", order.previous("D", library, 4_400, false))
        assertEquals("A", order.previous("D", library, 500, false))
        assertEquals("D", next("A"))
        assertEquals("C", next("D"))
        assertEquals("B", next("C"))
    }

    @Test fun shuffleDoesNotPickCurrentWhenAnAlternativeExists() {
        order.select("D")
        assertEquals("C", next("D", shuffle = true))
    }

    @Test fun previousWithoutHistoryUsesTheLibraryOnlyInOrderedMode() {
        order.select("C")
        assertEquals("C", order.previous("C", library, 0, true))
        assertEquals("B", order.previous("C", library, 0, false))
        assertEquals("A", order.previous("B", library, 0, false))
        assertEquals("A", order.previous("A", library, 0, false))
    }

    @Test fun repeatButtonOnlyTogglesTrackRepeat() {
        assertEquals(PlaybackMode.REPEAT_TRACK, PlaybackMode.NEXT.toggleRepeat())
        assertEquals(PlaybackMode.NEXT, PlaybackMode.REPEAT_TRACK.toggleRepeat())
    }

    private fun next(current: String, mode: PlaybackMode = PlaybackMode.NEXT, shuffle: Boolean = false) =
        order.after(current, library, queue, mode, shuffle)
}
