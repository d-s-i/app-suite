package app.local.music

import org.junit.Assert.*
import org.junit.Test

class PresentationProgressTest {
    @Test fun unknownDurationAndNegativePositionDoNotRenderNegativeTime() {
        val progress = PlaybackProgress(-20, Long.MIN_VALUE)
        assertEquals(0f, progress.fraction)
        assertEquals("0:00", progress.elapsed)
        assertEquals("–:––", progress.total)
    }

    @Test fun elapsedAndFractionAreBoundedByDuration() {
        val progress = PlaybackProgress(150_999, 300_000)
        assertEquals("2:30", progress.elapsed)
        assertEquals("5:00", progress.total)
        assertEquals(.503f, progress.fraction, .001f)
        assertEquals(1f, PlaybackProgress(450_000, 300_000).fraction)
    }
}
