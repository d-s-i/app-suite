package app.local.music

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicTransportTest {
    private val transport = MusicTransport<String>()
    private val library = listOf("A", "B", "C")

    @Test fun selectingAndTogglingDoNotPerformPlayerOperationsThemselves() {
        assertEquals(TransportCommand.Load("A"), transport.select("A", null, false, false, false))
        assertEquals(TransportCommand.None, transport.select("A", "A", true, true, false))
        assertEquals(TransportCommand.Play, transport.toggle(playing = false, ended = false))
        assertEquals(TransportCommand.Pause, transport.toggle(playing = true, ended = false))
        assertEquals(TransportCommand.Restart, transport.select("A", "A", true, false, true))
    }

    @Test fun previousUsesHistoryOrRestartsAndDoesNotConsumeQueuedTracks() {
        transport.select("A", null, false, false, false)
        transport.enqueue("C")
        assertEquals(TransportCommand.None, transport.previous("A", false, library, 0, false))
        assertEquals(TransportCommand.None, transport.previous(null, true, library, 0, false))
        assertEquals(TransportCommand.Load("C"), transport.advance("A", true, library, PlaybackMode.NEXT, false, true))
        transport.enqueue("B")
        assertEquals(TransportCommand.Restart, transport.previous("C", true, library, 3_000, false))
        assertEquals(TransportCommand.Load("A"), transport.previous("C", true, library, 1_000, false))
        assertEquals(listOf("B"), transport.entries.map { it.track })
    }

    @Test fun naturalRepeatAndNotReadyPreserveTheQueueButManualNextConsumesIt() {
        transport.select("A", null, false, false, false)
        transport.enqueue("C")
        assertEquals(TransportCommand.None, transport.advance("A", false, library, PlaybackMode.NEXT, false, true))
        assertEquals(TransportCommand.Restart,
            transport.advance("A", true, library, PlaybackMode.REPEAT_TRACK, false, false))
        assertEquals(listOf("C"), transport.entries.map { it.track })
        assertEquals(TransportCommand.Load("C"),
            transport.advance("A", true, library, PlaybackMode.REPEAT_TRACK, false, true))
        assertEquals(emptyList<QueueEntry<String>>(), transport.entries)
        assertEquals(TransportCommand.Load("B"), transport.advance("C", true, library, PlaybackMode.NEXT, false, false))
    }
}
