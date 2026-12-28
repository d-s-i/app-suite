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
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class TransportFeedbackTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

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
            // Ignore capture-edge antialiasing while keeping the inset focus stroke in the sample.
            return (1 until image.height - 1).map { image[image.width / 2, it] }
        }
        val baseline = pixels()
        val hover = HoverInteraction.Enter()
        runBlocking { source.emit(hover) }
        assertEquals(baseline, pixels())
        val focus = FocusInteraction.Focus()
        runBlocking { source.emit(focus) }
        assertTrue(pixels().any { it.red > .5f && it.blue < .5f })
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
        fun hasFocusRing(): Boolean {
            val pixels = node.captureToImage().toPixelMap()
            return (0 until pixels.height).any { y ->
                val pixel = pixels[pixels.width / 2, y]
                pixel.red > .5f && pixel.blue < .5f
            }
        }
        assertEquals(Color.Blue, corner())
        assertFalse(hasFocusRing())
        val press = PressInteraction.Press(Offset.Zero)
        runBlocking { source.emit(press) }
        assertEquals(Color.White, corner())
        val focus = FocusInteraction.Focus()
        runBlocking { source.emit(focus); source.emit(PressInteraction.Release(press)) }
        assertEquals(Color.Blue, corner())
        assertTrue(hasFocusRing())
        runBlocking { source.emit(FocusInteraction.Unfocus(focus)) }
        assertFalse(hasFocusRing())
    }
}
