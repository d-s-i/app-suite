package app.local.music

import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test

class PhoneLayoutTest {
    @Test fun artworkKeepsPortraitProportionsAndLeavesRoomOnShortScreens() {
        assertEquals(200.dp, playerArtworkSize(320.dp, 560.dp))
        assertEquals(105.dp, playerArtworkSize(800.dp, 262.5.dp))
        assertEquals(300.dp, playerArtworkSize(480.dp, 850.dp))
    }

    @Test fun largerArtworkUsesLessSpacingAtTheSameAvailableHeight() {
        val height = 564.dp
        val compactArtwork = playerArtworkSize(320.dp, height)
        val wideArtwork = playerArtworkSize(360.dp, height)
        assertTrue(playerSectionGap(compactArtwork, height) > playerSectionGap(wideArtwork, height))
        assertTrue(playerArtworkTopGap(compactArtwork, height) > playerArtworkTopGap(wideArtwork, height))
        assertEquals(12.dp, playerSectionGap(90.dp, 230.dp))
    }

    @Test fun playbackButtonKeepsReferenceProportionsWithBoundedTouchSize() {
        assertEquals(48.dp, primaryPlaybackSize(320.dp, fullPlayer = true))
        assertEquals(48.dp, primaryPlaybackSize(360.dp, fullPlayer = false))
        assertEquals(52f, primaryPlaybackSize(360.dp, fullPlayer = true).value, .01f)
        assertEquals(64.dp, primaryPlaybackSize(480.dp, fullPlayer = true))
    }

    @Test fun shortQueueUsesAllAvailableHeightWithoutChangingPortraitExpansion() {
        assertEquals(1f, queuePanelFraction(300.dp, false))
        assertEquals(.61f, queuePanelFraction(560.dp, false))
        assertEquals(1f, queuePanelFraction(560.dp, true))
    }
}
