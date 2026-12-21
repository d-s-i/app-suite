package app.local.audiobook

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.suite.design.SuiteTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Focused geometry regression for the app-owned player, separate from Gherkin acceptance. */
class PlayerLayoutTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val seekRequests = mutableListOf<Long>()
    private val skipRequests = mutableListOf<Long>()
    private val speedRequests = mutableListOf<Float>()
    private val sample = AudioBook(
        id = "layout-example", title = "Un titre de livre audio", author = "Auteur inconnu",
        coverUri = null, duration = 180_000L, folder = true,
        tracks = listOf(
            AudioTrack("01.mp3", "content://layout/01", 60_000L),
            AudioTrack("02.m4a", "content://layout/02", 60_000L),
            AudioTrack("03.mp3", "content://layout/03", 60_000L)
        )
    )

    private fun bounds(tag: String) = ui.onNodeWithTag(tag, useUnmergedTree = true)
        .assertExists().fetchSemanticsNode().boundsInRoot

    private fun checkLayout(fontScale: Float, speedValue: Float = 1f) {
        val displayDensity = ui.density.density
        ui.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                CompositionLocalProvider(LocalDensity provides Density(displayDensity, fontScale)) {
                    SuiteTheme {
                        Box(contentAlignment = Alignment.Center) {
                            PlayerScreen(sample, speedValue, onSpeed = { speedRequests += it },
                                onSeek = { seekRequests += it }, onSkip = { skipRequests += it },
                                modifier = Modifier.width(288.dp))
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
        val screen = bounds("player-screen")
        val cover = bounds("generic-cover")
        val chapter = bounds("open-chapters")
        val progress = bounds("progress")
        val play = bounds("play-pause")
        val backward = bounds("backward")
        val forward = bounds("forward")
        val speed = bounds("speed-label-adjuster")
        assertTrue("Multiplier has no reserved space for a side indicator",
            kotlin.math.abs(bounds("speed-label").center.x - speed.center.x) <= 1f)
        assertTrue("Cover stays centered and above chapters", cover.bottom < chapter.top &&
            kotlin.math.abs(cover.center.x - screen.center.x) <= 1f)
        assertTrue("Chapter and timeline stay above the transport", chapter.bottom <= progress.top && progress.bottom < play.top)
        assertTrue("Skipping flanks the central play button",
            backward.right <= play.left && play.right <= forward.left)
        assertTrue("Chapter navigation flanks its title above progress",
            bounds("previous-chapter").right <= chapter.left && chapter.right <= bounds("next-chapter").left)
        assertTrue("Play remains centered", kotlin.math.abs(play.center.x - screen.center.x) <= 1f)
        assertTrue("The borderless multiplier is directly beside +15 seconds even on a narrow screen",
            speed.left >= forward.right)
        listOf("backward-icon", "forward-icon", "speed-label").forEach { tag ->
            assertTrue("$tag must be visually centered on the Play/Pause axis",
                kotlin.math.abs(bounds(tag).center.y - play.center.y) <= 1f)
        }
        assertTrue("Back and forward are equally spaced from Play/Pause",
            kotlin.math.abs((play.center.x - backward.center.x) - (forward.center.x - play.center.x)) <= 1f)
        assertTrue("Buttons do not overlap the centered play action",
            backward.right <= play.left && speed.left >= play.right)
        assertTrue("Playback controls remain on screen at font scale $fontScale",
            maxOf(play.bottom, speed.bottom) <= screen.bottom)
    }

    @Test fun playerOrderAtNormalTextScale() = checkLayout(1f)
    @Test fun playerOrderAtLargeTextScale() = checkLayout(1.6f)
    @Test fun longMultiplierFitsNextToForwardOnNarrowScreen() = checkLayout(1.6f, 1.75f)

    @Test fun chapterlessBookKeepsCompactMultiplierNextToForwardAndSpeedChoices() {
        ui.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                SuiteTheme { PlayerScreen(sample.copy(folder = false, tracks = sample.tracks.take(1), duration = 60_000L),
                    1f, onSpeed = { speedRequests += it }, onSeek = {}, onSkip = {}) }
            }
        }
        ui.onNodeWithTag("open-chapters").assertDoesNotExist()
        assertTrue(bounds("speed-label-adjuster").left >= bounds("forward").right)
        ui.onNodeWithTag("speed-label", useUnmergedTree = true).assertTextEquals("1×")
        val wheel = ui.onNodeWithTag("speed-label-adjuster", useUnmergedTree = true)
        wheel.performTouchInput {
            swipe(Offset(center.x, height * .9f), Offset(center.x, height * .1f), durationMillis = 400)
        }
        ui.runOnIdle { assertTrue(speedRequests.isNotEmpty() && speedRequests.last() > 1f) }
        ui.onNodeWithTag("speed-label-popup").assertDoesNotExist()
        ui.runOnIdle { speedRequests.clear() }
        wheel.performClick()
        ui.onNodeWithTag("speed-label-popup-list").performScrollToIndex(7)
        ui.onNodeWithTag("speed-label-popup-item-7").performClick()
        ui.runOnIdle { org.junit.Assert.assertEquals(listOf(2f), speedRequests) }
    }

    @Test fun tappingOrDraggingTheTimelineRequestsTheVisiblePosition() {
        checkLayout(1f)
        ui.onNodeWithTag("progress").performTouchInput { click(center) }
        ui.runOnIdle { org.junit.Assert.assertEquals(90_000L, seekRequests.last()) }
        ui.onNodeWithTag("progress").performTouchInput {
            swipe(Offset(width * .75f, height / 2f),
                Offset(width * .25f, height / 2f), durationMillis = 400)
        }
        ui.runOnIdle { assertTrue("Dragging backwards must seek earlier", seekRequests.last() in 43_000L..47_000L) }
    }

    @Test fun timelineAccessibilityCanSeekExactlyAndMissingFileCannot() {
        checkLayout(1f)
        ui.onNodeWithTag("progress").performSemanticsAction(SemanticsActions.SetProgress) { action ->
            assertTrue(action(60_000f))
        }
        ui.runOnIdle { org.junit.Assert.assertEquals(60_000L, seekRequests.last()) }
        ui.activityRule.scenario.onActivity { activity ->
            activity.setContent { SuiteTheme { PlayerScreen(sample.copy(missing = true), 1f, onSpeed = {}, onSeek = { seekRequests += it }, onSkip = { skipRequests += it }) } }
        }
        ui.onNodeWithTag("progress").assert(SemanticsMatcher("disabled progress") {
            !it.config.contains(SemanticsActions.SetProgress)
        })
    }
}
