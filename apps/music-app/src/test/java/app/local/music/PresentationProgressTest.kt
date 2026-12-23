package app.local.music

import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test

class PresentationProgressTest {
    @Test fun unknownDurationAndNegativePositionDoNotRenderNegativeTime() {
        val progress = PlaybackProgress(-20, Long.MIN_VALUE)
        assertEquals(0f, progress.fraction)
        assertEquals("0:00", progress.elapsed)
        assertEquals("–:––", progress.total)
    }

    @Test fun miniPlayerScalesWithinReadableTouchTargetBounds() {
        assertEquals(44.dp, miniPlayerArtworkSize(288.dp))
        assertEquals(47.84f, miniPlayerArtworkSize(368.dp).value, .01f)
        assertEquals(52.dp, miniPlayerArtworkSize(448.dp))
        assertEquals(64.dp, miniPlayerHeight(288.dp))
        assertEquals(72.dp, miniPlayerHeight(448.dp))
    }

    @Test fun elapsedAndFractionAreBoundedByDuration() {
        val progress = PlaybackProgress(150_999, 300_000)
        assertEquals("2:30", progress.elapsed)
        assertEquals("5:00", progress.total)
        assertEquals(.503f, progress.fraction, .001f)
        assertEquals(1f, PlaybackProgress(450_000, 300_000).fraction)
    }
}
