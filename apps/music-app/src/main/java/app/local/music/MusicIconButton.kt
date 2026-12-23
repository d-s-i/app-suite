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

/** Music's compact transport uses the shared button without a painted mouse-hover rectangle. */
@Composable
internal fun MusicIconButton(resource: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    size: Dp = 48.dp, emphasized: Boolean = false, mirrored: Boolean = false, accentIcon: Boolean = false,
    iconModifier: Modifier = Modifier, iconSize: Dp = 24.dp) {
    CompositionLocalProvider(LocalIndication provides TransportFeedback(SuiteColors.current().Ink)) {
        SuiteIconButton(resource, label, onClick, modifier.pointerHoverIcon(PointerIcon.Hand), size = size,
            emphasized = emphasized, mirrored = mirrored, accentIcon = accentIcon, iconModifier = iconModifier,
            iconSize = iconSize)
    }
}

internal data class TransportFeedback(val focusColor: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        TransportFeedbackNode(interactionSource, focusColor)
}

private class TransportFeedbackNode(private val source: InteractionSource, private val focusColor: Color) :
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
        if (pressed) scale(.92f) { this@draw.drawContent() } else drawContent()
        if (focused) drawCircle(focusColor, radius = size.minDimension / 2 - 2.dp.toPx(), style = Stroke(1.dp.toPx()))
    }
}
