package app.local.music

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.suite.design.SuiteColors

@Composable
internal fun musicPanelSurface(): Color {
    val colors = SuiteColors.current()
    return lerp(colors.Background, colors.Soft, .45f)
}

internal fun queuePanelFraction(height: Dp, expanded: Boolean): Float =
    if (expanded || height < 400.dp) 1f else .61f

@Composable
internal fun BoxScope.MusicPanel(visible: Boolean, expandable: Boolean, dismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(visible, Modifier.matchParentSize(), enter = fadeIn(tween(240)), exit = fadeOut(tween(200))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .70f)).clickable(onClick = dismiss))
    }
    AnimatedVisibility(visible, Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it },
        exit = slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it }) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            var expanded by remember { mutableStateOf(false) }
            val canExpand = expandable && queuePanelFraction(maxHeight, false) < 1f
            val fraction by animateFloatAsState(queuePanelFraction(maxHeight, expanded), tween(260, easing = FastOutSlowInEasing),
                label = "queue expansion")
            Column(Modifier.fillMaxWidth()
                .then(if (expandable) Modifier.fillMaxHeight(fraction) else Modifier.wrapContentHeight())
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(musicPanelSurface()).padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag(if (expandable) "queue-panel" else "track-actions-panel")) {
                PanelGrip(canExpand, expand = { expanded = true }, lower = {
                    if (expanded && canExpand) expanded = false else dismiss()
                })
                content()
            }
        }
    }
}

@Composable
private fun PanelGrip(expandable: Boolean, expand: () -> Unit, lower: () -> Unit) {
    val raisePanel by rememberUpdatedState(expand)
    val lowerPanel by rememberUpdatedState(lower)
    Box(Modifier.fillMaxWidth().height(24.dp).semantics { contentDescription = "Poignée du panneau" }
        .pointerInput(expandable) {
            var drag = 0f
            detectVerticalDragGestures(onDragStart = { drag = 0f }, onDragEnd = {
                when {
                    drag <= -32.dp.toPx() && expandable -> raisePanel()
                    drag >= 32.dp.toPx() -> lowerPanel()
                }
            }) { change, amount -> change.consume(); drag += amount }
        }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(36.dp, 4.dp).clip(RoundedCornerShape(4.dp)).background(SuiteColors.current().Muted))
    }
}
