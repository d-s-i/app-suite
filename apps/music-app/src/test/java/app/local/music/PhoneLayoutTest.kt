package app.local.music

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneLayoutTest {
    @Test fun artworkKeepsPortraitProportionsAndLeavesRoomOnShortScreens() {
        assertEquals(240.dp, playerArtworkSize(320.dp, 560.dp))
        assertEquals(126.dp, playerArtworkSize(800.dp, 262.5.dp))
        assertEquals(340.dp, playerArtworkSize(480.dp, 850.dp))
    }

    @Test fun playbackButtonScalesWithinBounds() {
        assertEquals(64.dp, primaryPlaybackSize(240.dp))
        assertEquals(72.dp, primaryPlaybackSize(360.dp))
        assertEquals(84.dp, primaryPlaybackSize(480.dp))
    }

    @Test fun shortQueueUsesAllAvailableHeightWithoutChangingPortraitExpansion() {
        assertEquals(1f, queuePanelFraction(300.dp, false))
        assertEquals(.61f, queuePanelFraction(560.dp, false))
        assertEquals(1f, queuePanelFraction(560.dp, true))
    }
}
