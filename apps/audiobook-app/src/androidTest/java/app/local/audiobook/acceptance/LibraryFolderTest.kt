package app.local.audiobook.acceptance

import androidx.compose.ui.test.*
import org.junit.Test

class LibraryFolderTest : AudiobookSteps() {
    @Test fun rememberedLibraryImportsDirectBookFoldersWithoutResettingProgress() {
        resetFixture()
        chooseLibraryRootFixture()
        ui.waitUntil(10_000) { ui.onAllNodesWithTag("refresh-library-folder", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        tag("back-to-library").performClick()
        tag("book-Récit").assertExists()
        tag("book-Atlas").assertDoesNotExist()
        tag("book-Voyage.m4a").assertDoesNotExist()
        tag("book-subfolder").assertDoesNotExist()
        tag("book-Récit").performClick()
        tag("forward").performClick()
        tag("elapsed").assertTextEquals("00:00:15")
        tag("back-to-library").performClick()
        ui.activityRule.scenario.recreate()
        tag("library-settings").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithTag("refresh-library-folder", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        tag("refresh-library-folder").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithTag("refresh-library-folder", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        tag("back-to-library").performClick()
        ui.onAllNodesWithTag("book-Récit", useUnmergedTree = true).assertCountEquals(1)
        tag("book-Récit").performClick()
        tag("elapsed").assertTextEquals("00:00:15")
    }
}
