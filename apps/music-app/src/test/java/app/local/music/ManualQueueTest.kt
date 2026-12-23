package app.local.music

import org.junit.Assert.assertEquals
import org.junit.Test

class ManualQueueTest {
    @Test fun appendsAndMovesOnlyTheRequestedEntry() {
        val queue = ManualQueue<String>()
        queue.add("B")
        queue.add("C")
        queue.add("D")
        assertEquals(listOf("B", "C", "D"), queue.entries.map { it.track })
        queue.move(queue.entries[1].id, -1)
        assertEquals(listOf("C", "B", "D"), queue.entries.map { it.track })
    }

    @Test fun duplicateTracksHaveIndependentEntriesAndMovesClampAtEnds() {
        val queue = ManualQueue<String>()
        repeat(2) { queue.add("B") }
        val original = queue.entries.toList()
        queue.move(original.last().id, -20)
        assertEquals(original.reversed(), queue.entries)
        queue.move(original.last().id, 20)
        queue.move(-1, -1)
        assertEquals(original, queue.entries)
    }
}
