package app.local.music

import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test

class PhoneLayoutTest {
    @Test fun artworkKeepsPortraitProportionsAndLeavesRoomOnShortScreens() {
        assertEquals(212.16f, playerArtworkSize(272.dp, 560.dp).value, .01f)
        assertEquals(105.dp, playerArtworkSize(752.dp, 262.5.dp))
        assertEquals(300.dp, playerArtworkSize(432.dp, 850.dp))
    }

    @Test fun shortQueueUsesAllAvailableHeightWithoutChangingPortraitExpansion() {
        assertEquals(1f, queuePanelFraction(300.dp, false))
        assertEquals(.68f, queuePanelFraction(560.dp, false))
        assertEquals(1f, queuePanelFraction(560.dp, true))
    }
}
