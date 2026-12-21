package app.local.audiobook.acceptance

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import org.junit.Test

/** New owner-approved contract; older Gherkin remaining-time assertions need Specifier revision. */
class PlayerTimeControlsTest : AudiobookSteps() {
    private fun elapsed() = tag("elapsed").fetchSemanticsNode().config[SemanticsProperties.Text].single().text

    @Test fun skipWorksBeforePlayAndAfterPauseWhileRightSideShowsTotalDuration() {
        prepareFixtureFile("Voyage.m4a")
        tag("book-Voyage.m4a").performClick()
        tag("total-duration").assertTextEquals("00:05:00")
        tag("backward").performClick()
        tag("elapsed").assertTextEquals("00:00:00")
        // The visible « 15 » caption is part of the same touch target as its icon.
        ui.onNode(hasText("15") and hasAnyAncestor(hasTestTag("forward")), useUnmergedTree = true)
            .performTouchInput { click(center) }
        ui.waitUntil(5_000) { elapsed() == "00:00:15" }
        tag("forward").performClick()
        ui.waitUntil(5_000) { elapsed() == "00:00:30" }
        tag("backward").performClick()
        ui.waitUntil(5_000) { elapsed() == "00:00:15" }
        tag("total-duration").assertTextEquals("00:05:00")
        tag("back-to-library").performClick()
        tag("book-Voyage.m4a").performClick()
        tag("elapsed").assertTextEquals("00:00:15")

        tag("play-pause").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty() }
        tag("play-pause").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Lire").fetchSemanticsNodes().isNotEmpty() }
        val before = elapsed()
        tag("forward").performClick()
        ui.waitUntil(5_000) { elapsed() != before }
        tag("total-duration").assertTextEquals("00:05:00")
    }
}
