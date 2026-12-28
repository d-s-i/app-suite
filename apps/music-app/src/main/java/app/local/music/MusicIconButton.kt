package app.local.music

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.suite.design.SuiteColors
import app.suite.design.SuiteIconButton
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

internal fun Modifier.flowHandPointer(): Modifier = pointerHoverIcon(PointerIcon.Hand)

/** Flow's non-icon controls acknowledge presses and keyboard focus, but not mouse hover. */
@Composable
internal fun FlowControlFeedback(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIndication provides TransportFeedback(SuiteColors.current().Accent, roundFocus = false),
        content = content)
}

/** Flow's compact transport uses the shared button without a painted mouse-hover rectangle. */
@Composable
internal fun MusicIconButton(resource: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    size: Dp = 48.dp, emphasized: Boolean = false, mirrored: Boolean = false, accentIcon: Boolean = false,
    iconModifier: Modifier = Modifier, iconSize: Dp = 24.dp) {
    CompositionLocalProvider(LocalIndication provides TransportFeedback(SuiteColors.current().Ink)) {
        SuiteIconButton(resource, label, onClick, modifier.flowHandPointer(), size = size,
            emphasized = emphasized, mirrored = mirrored, accentIcon = accentIcon, iconModifier = iconModifier,
            iconSize = iconSize)
    }
}

internal data class TransportFeedback(val focusColor: Color, val roundFocus: Boolean = true) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        TransportFeedbackNode(interactionSource, focusColor, roundFocus)
}

private class TransportFeedbackNode(private val source: InteractionSource, private val focusColor: Color,
    private val roundFocus: Boolean) :
    Modifier.Node(), DrawModifierNode {
    private var pressed = false
    private var focused = false

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { event ->
                when (event) {
                    is PressInteraction.Press -> pressed = true
                    is PressInteraction.Release, is PressInteraction.Cancel -> pressed = false
                    is FocusInteraction.Focus -> focused = true
                    is FocusInteraction.Unfocus -> focused = false
                    else -> return@collect
                }
                invalidateDraw()
            }
        }
    }

    override fun onDetach() {
        pressed = false
        focused = false
    }

    override fun ContentDrawScope.draw() {
        if (pressed) scale(if (roundFocus) .92f else .98f) { this@draw.drawContent() } else drawContent()
        if (!focused) return
        val inset = 2.dp.toPx()
        val stroke = Stroke(1.dp.toPx())
        if (roundFocus) {
            drawCircle(focusColor, radius = (size.minDimension / 2 - inset).coerceAtLeast(0f), style = stroke)
        } else if (size.minDimension > 2 * inset) {
            drawRoundRect(focusColor, topLeft = Offset(inset, inset),
                size = Size(size.width - 2 * inset, size.height - 2 * inset),
                cornerRadius = CornerRadius(8.dp.toPx()), style = stroke)
        }
    }
}
