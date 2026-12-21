package app.local.audiobook

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class TransportLayoutTest {
    @Test fun compactPlayButtonKeepsRoomForTransportOnNarrowOrLargeTextLayouts() {
        assertEquals(56.dp, transportPlaySize(299.dp, 1f))
        assertEquals(56.dp, transportPlaySize(320.dp, 1.31f))
        assertEquals(68.dp, transportPlaySize(300.dp, 1.3f))
    }
}
