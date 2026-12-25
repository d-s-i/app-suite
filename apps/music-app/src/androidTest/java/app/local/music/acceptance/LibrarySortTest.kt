package app.local.music.acceptance

import org.junit.Test

class LibrarySortTest : MusicSteps() {
    @Test fun changingSortReordersLibraryAndSurvivesReopening() = verifyLibrarySortPersistence()
}
