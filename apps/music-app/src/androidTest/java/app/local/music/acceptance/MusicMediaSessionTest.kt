package app.local.music.acceptance

import org.junit.Test

class MusicMediaSessionTest : MusicSteps() {
    @Test fun musicMediaSessionPausesAndResumesFromTheSamePosition() = verifyMusicMediaSession()

    @Test fun musicMediaSessionRestartsEndedTrackFromTheBeginning() = verifyMusicMediaSessionRestartsEndedTrack()

    @Test fun stopAfterTrackOverridesRepeatAndPreservesQueue() = verifyStopAfterCurrentMusicTrack()
}
