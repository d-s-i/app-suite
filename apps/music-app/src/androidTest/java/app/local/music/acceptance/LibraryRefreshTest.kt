package app.local.music.acceptance

import org.junit.Test

class LibraryRefreshTest : MusicSteps() {
    @Test fun removesDeletedTracksWhenTheSameActivityResumes() = verifyLibraryRefreshOnResume()
}
