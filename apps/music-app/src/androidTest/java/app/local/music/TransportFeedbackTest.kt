package app.local.music

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class TransportFeedbackTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun assertFocusStroke(baseline: List<Color>, focused: List<Color>) {
        assertEquals(baseline.size, focused.size)
        val expectedInset = with(ui.density) { 2.dp.toPx() }
        // Sample pixel centers around both crossings of the inset stroke, not pure red:
        // a 1px antialiased stroke can straddle two pixels on a blue background.
        for (edge in listOf(expectedInset, baseline.size - expectedInset)) {
            assertTrue("Missing focus stroke near y=$edge", focused.indices.any { y ->
                abs(y + .5f - edge) <= 1f &&
                    focused[y].red - baseline[y].red > .2f && baseline[y].blue - focused[y].blue > .2f
            })
        }
    }

    @Test fun rectangularControlDoesNotPaintHoverButKeepsFocus() {
        val source = MutableInteractionSource()
        ui.runOnIdle {
            ui.activity.setContent {
                Box(Modifier.size(120.dp, 48.dp).testTag("feedback")
                    .indication(source, TransportFeedback(Color.Red, roundFocus = false))
                    .background(Color.Blue))
            }
        }
        fun pixels(): List<Color> {
            val image = ui.onNodeWithTag("feedback").captureToImage().toPixelMap()
            return (0 until image.height).map { image[image.width / 2, it] }
        }
        val baseline = pixels()
        val hover = HoverInteraction.Enter()
        runBlocking { source.emit(hover) }
        assertEquals(baseline, pixels())
        val focus = FocusInteraction.Focus()
        runBlocking { source.emit(focus) }
        assertFocusStroke(baseline, pixels())
        runBlocking { source.emit(HoverInteraction.Exit(hover)); source.emit(FocusInteraction.Unfocus(focus)) }
        assertEquals(baseline, pixels())
    }

    @Test fun pressShrinksTheControlAndFocusDrawsAnIndependentRing() {
        val source = MutableInteractionSource()
        ui.runOnIdle {
            ui.activity.setContent {
                Box(Modifier.size(64.dp).testTag("feedback").background(Color.White)) {
                    Box(Modifier.fillMaxSize().indication(source, TransportFeedback(Color.Red))) {
                        Box(Modifier.fillMaxSize().background(Color.Blue))
                    }
                }
            }
        }
        val node = ui.onNodeWithTag("feedback")
        fun corner(): Color = node.captureToImage().toPixelMap()[1, 1]
        fun centerPixels(): List<Color> {
            val pixels = node.captureToImage().toPixelMap()
            return (0 until pixels.height).map { pixels[pixels.width / 2, it] }
        }
        assertEquals(Color.Blue, corner())
        val baseline = centerPixels()
        assertTrue(baseline.all { it == Color.Blue })
        val press = PressInteraction.Press(Offset.Zero)
        runBlocking { source.emit(press) }
        assertEquals(Color.White, corner())
        val focus = FocusInteraction.Focus()
        runBlocking { source.emit(focus); source.emit(PressInteraction.Release(press)) }
        assertEquals(Color.Blue, corner())
        assertFocusStroke(baseline, centerPixels())
        runBlocking { source.emit(FocusInteraction.Unfocus(focus)) }
        assertEquals(baseline, centerPixels())
    }
}
