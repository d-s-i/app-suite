package app.local.music.acceptance

import org.junit.Test

class BackgroundPlaybackTest : MusicSteps() {
    @Test fun playbackAndQueueContinueWithActivityStopped() = verifyBackgroundPlayback()
}
