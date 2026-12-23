package app.local.music

import org.junit.Assert.*
import org.junit.Test

class MusicScreenStateTest {
    @Test fun backFromQueuePreservesTheUnderlyingPlayer() {
        val screen = MusicScreenState()
        screen.changePlayerVisibility(true)
        screen.changeQueueVisibility(true)
        screen.back()
        assertFalse(screen.showQueue)
        assertTrue(screen.showPlayer)
        assertTrue(screen.handlesBack)
        screen.back()
        assertFalse(screen.handlesBack)
    }
}
