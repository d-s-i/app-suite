package app.local.music

import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test

class PhoneLayoutTest {
    @Test fun artworkKeepsPortraitProportionsAndLeavesRoomOnShortScreens() {
        assertEquals(240.dp, playerArtworkSize(320.dp, 560.dp))
        assertEquals(126.dp, playerArtworkSize(800.dp, 262.5.dp))
        assertEquals(340.dp, playerArtworkSize(480.dp, 850.dp))
    }

    @Test fun largerArtworkUsesLessSpacingAtTheSameAvailableHeight() {
        val height = 564.dp
        val compactArtwork = playerArtworkSize(320.dp, height)
        val wideArtwork = playerArtworkSize(360.dp, height)
        assertTrue(playerSectionGap(compactArtwork, height) > playerSectionGap(wideArtwork, height))
        assertTrue(playerArtworkTopOffset(640.dp) < playerArtworkTopOffset(900.dp))
        assertEquals(12.dp, playerSectionGap(90.dp, 230.dp))
    }

    @Test fun portraitControlsTrackReferenceCentersOnDifferentScreens() {
        for ((width, height) in listOf(320.dp to 560.dp, 360.dp to 592.dp, 360.dp to 752.dp, 480.dp to 850.dp)) {
            val art = playerArtworkSize(width, height)
            val transportHeight = primaryPlaybackSize(width) + 8.dp
            val detailsBottom = playerDetailsTopOffset(height, art) +
                playerDetailsHeight(hasArtist = true, playerSectionGap(art, height))
            val transport = playerTransportTopOffset(height, detailsBottom, transportHeight)
            val modes = playerModeControlsTopOffset(height, transport, transportHeight)
            assertEquals(.784f, (transport + transportHeight / 2) / height, .005f)
            assertTrue(modes >= transport + transportHeight + 12.dp)
            assertTrue(modes + 48.dp <= height)
        }
    }

    @Test fun portraitControlsKeepClearOfDetailsWhenSpaceIsTight() {
        val transport = playerTransportTopOffset(520.dp, 420.dp, 60.dp)
        val queue = playerModeControlsTopOffset(520.dp, transport, 60.dp)
        assertEquals(432.dp, transport)
        assertEquals(504.dp, queue)
        assertFalse(playerUsesAnchors(520.dp, 1f, queue))
        assertFalse(playerUsesAnchors(800.dp, 1.5f, 690.dp))
        assertTrue(playerUsesAnchors(640.dp, 1f, 550.dp))
    }

    @Test fun portraitOuterControlsFollowReferenceWithoutShrinkingTargets() {
        assertEquals(.094f, (playerControlInset(360.dp) + 24.dp) / 360.dp, .001f)
        assertEquals(.094f, (playerControlInset(480.dp) + 24.dp) / 480.dp, .001f)
        assertEquals(0.dp, playerControlInset(240.dp))
    }

    @Test fun playbackButtonScalesWithinBounds() {
        assertEquals(56.dp, primaryPlaybackSize(240.dp))
        assertEquals(64.dp, primaryPlaybackSize(360.dp))
        assertEquals(76.dp, primaryPlaybackSize(480.dp))
    }

    @Test fun shortQueueUsesAllAvailableHeightWithoutChangingPortraitExpansion() {
        assertEquals(1f, queuePanelFraction(300.dp, false))
        assertEquals(.61f, queuePanelFraction(560.dp, false))
        assertEquals(1f, queuePanelFraction(560.dp, true))
    }
}
