package app.local.music

import org.junit.Assert.assertEquals
import org.junit.Test

class QueueDragTest {
    @Test fun targetMovesAfterCrossingTheNeighborMidpointAndStaysInsideTheQueue() {
        assertEquals(2, queueDragTarget(2, 4, -.4f))
        assertEquals(1, queueDragTarget(2, 4, -.6f))
        assertEquals(0, queueDragTarget(2, 4, -7f))
        assertEquals(4, queueDragTarget(2, 4, 7f))
    }

    @Test fun dropUsesTheEntryIdentityAndItsLatestPosition() {
        val entries = listOf(QueueEntry(10, "A"), QueueEntry(20, "B"), QueueEntry(30, "C"))
        val drag = QueueDrag(30).shift(20, 200f).shift(30, -60f)
        assertEquals(-1, drag.drop(entries, 50f))
        assertEquals(-1, drag.drop(entries.drop(1), 50f))
        assertEquals(null, drag.drop(entries.take(2), 50f))
        assertEquals(50f, drag.rowOffset(1, 2, 2, 50f))
    }

    @Test fun onlyDisplacedNeighborsMoveTowardTheGap() {
        assertEquals(listOf(0, 1, 1, 0), (0..3).map { queueDragNeighborOffset(it, 3, 1) })
        assertEquals(listOf(0, -1, -1, 0), (0..3).map { queueDragNeighborOffset(it, 0, 2) })
        assertEquals(listOf(0, 0, 0), (0..2).map { queueDragNeighborOffset(it, 1, 1) })
    }
}
