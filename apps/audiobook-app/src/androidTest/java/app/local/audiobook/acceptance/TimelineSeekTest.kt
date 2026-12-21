package app.local.audiobook.acceptance

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import app.local.audiobook.BookCatalog
import app.local.audiobook.PlaybackService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Focused UI regression for owner-requested seeking, separate from approved Gherkin IDs. */
class TimelineSeekTest : AudiobookSteps() {
    private fun elapsedMs(): Long {
        val parts = tag("elapsed").fetchSemanticsNode().config[SemanticsProperties.Text]
            .single().text.split(':').map(String::toLong)
        return (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000
    }

    @Test fun timelineSeeksAcrossTracksInOneFolderBook() {
        prepareFixtureFolder("Récit") // Three distinct 65-second tracks.
        tag("book-Récit").performClick()
        tag("progress").performTouchInput { click(Offset(width * .75f, height / 2f)) }
        ui.waitUntil(10_000) { elapsedMs() in 144_000L..148_000L }
        ui.onNodeWithText("Chapitres · 03.mp3").assertIsDisplayed()

        tag("play-pause").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty() }
        tag("progress").performTouchInput {
            swipe(Offset(width * .75f, height / 2f), Offset(width * .2f, height / 2f), durationMillis = 400)
        }
        ui.waitUntil(10_000) { elapsedMs() in 38_000L..41_000L }
        ui.onNodeWithText("Chapitres · 01.mp3").assertIsDisplayed()
        tag("play-pause").assert(hasContentDescription("Pause"))
    }

    @Test fun naturalTrackEndAdvancesPlaybackAndFinalTrackSavesTheBookEnd() {
        prepareFixtureFolder("Récit")
        tag("book-Récit").performClick()
        tag("progress").performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(62_000f)) }
        ui.waitUntil(10_000) { elapsedMs() == 62_000L }
        tag("play-pause").performClick()
        ui.waitUntil(15_000) {
            elapsedMs() >= 65_000L && ui.onAllNodesWithText("Chapitres · 02.m4a").fetchSemanticsNodes().isNotEmpty()
        }
        tag("play-pause").assert(hasContentDescription("Pause"))

        val catalog = BookCatalog(ui.activity)
        val duration = catalog.all().single().duration
        tag("progress").performSemanticsAction(SemanticsActions.SetProgress) {
            assertTrue(it((duration - 3_000).toFloat()))
        }
        ui.waitUntil(10_000) { elapsedMs() == duration / 1_000 * 1_000 && !PlaybackService.playing.value }
        tag("play-pause").assert(hasContentDescription("Lire"))
        assertEquals(duration, catalog.all().single().position)
    }

    @Test fun pausedTimelineAcceptsTheStartAndEndOfTheBook() {
        prepareFixtureFile("Voyage.m4a")
        tag("book-Voyage.m4a").performClick()
        tag("play-pause").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty() }
        tag("play-pause").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Lire").fetchSemanticsNodes().isNotEmpty() }
        tag("total-duration").assertTextEquals("00:05:00")
        val progress = tag("progress")
        // Request the advertised end of the slider, not a millisecond value inferred from its rounded label.
        val end = progress.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].range.endInclusive
        progress.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(end)) }
        try { ui.waitUntil(3_000) { elapsedMs() == 300_000L } }
        catch (failure: Throwable) {
            throw AssertionError("End seek requested=$end, displayed=${elapsedMs()}, stored=" +
                BookCatalog(ui.activity).all().map { it.title to it.position } +
                ", playing=${PlaybackService.playing.value}", failure)
        }
        tag("progress").performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(0f)) }
        ui.waitUntil(10_000) { elapsedMs() == 0L }
        tag("play-pause").assert(hasContentDescription("Lire"))
    }

    @Test fun tapDragAndAccessibleSeekPersistWithoutResettingPlayback() {
        prepareFixtureFile("Voyage.m4a") // 05:00 original synthetic audio via the real Android picker.
        tag("book-Voyage.m4a").performClick()
        tag("progress").performTouchInput { click(center) }
        ui.waitUntil(10_000) { elapsedMs() == 150_000L }
        tag("total-duration").assertTextEquals("00:05:00")
        tag("back-to-library").performClick()
        tag("book-Voyage.m4a").performClick()
        tag("elapsed").assertTextEquals("00:02:30") // Seek before first play is saved.

        tag("play-pause").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Pause").fetchSemanticsNodes().isNotEmpty() }
        tag("progress").performTouchInput {
            swipe(Offset(width * .8f, height / 2f), Offset(width * .2f, height / 2f), durationMillis = 400)
        }
        ui.waitUntil(10_000) { elapsedMs() in 60_000L..62_000L }
        tag("play-pause").assert(hasContentDescription("Pause")) // Dragging doesn't pause playback.
        tag("play-pause").performClick()
        ui.waitUntil(10_000) { ui.onAllNodesWithContentDescription("Lire").fetchSemanticsNodes().isNotEmpty() }
        tag("progress").performSemanticsAction(SemanticsActions.SetProgress) { action ->
            assertTrue(action(30_000f))
        }
        ui.waitUntil(10_000) { elapsedMs() == 30_000L }
        tag("back-to-library").performClick()
        tag("book-Voyage.m4a").performClick()
        tag("elapsed").assertTextEquals("00:00:30") // Paused seek persists per book.
    }
}
