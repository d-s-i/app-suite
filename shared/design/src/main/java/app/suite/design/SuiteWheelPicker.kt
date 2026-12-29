package app.suite.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.defaultNorm
import me.proton.core.compose.theme.defaultStrongNorm
import kotlin.math.abs

private fun activeColor(active: Boolean, selected: Color, rest: Color): Color = if (active) selected else rest
private fun choiceLabel(displayValue: String?, options: List<String>, index: Int): String =
    displayValue ?: options[index]

private fun Modifier.inlineChoiceGestures(optionsSize: Int, stepPixels: Float,
    currentIndex: () -> Int, currentSelect: (Int) -> Unit, onDragging: (Boolean) -> Unit): Modifier =
    pointerInput(optionsSize) {
        var remainder = 0f
        detectVerticalDragGestures(
            onDragStart = { remainder = 0f; onDragging(true) },
            onDragEnd = { onDragging(false) },
            onDragCancel = { onDragging(false) }
        ) { change, amount ->
            remainder += amount
            val steps = (remainder / stepPixels).toInt()
            if (steps != 0) {
                currentSelect((currentIndex() - steps).coerceIn(0, optionsSize - 1))
                remainder -= steps * stepPixels
            }
            change.consume()
        }
    }

/** Reusable choice: swipe inline, or tap for a scrollable popup; only the enclosing app persists the draft. */
@Composable
fun SuiteWheelPicker(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit,
    tag: String, modifier: Modifier = Modifier, startPadding: Dp = 12.dp, displayValue: String? = null,
    step: Dp = 16.dp, title: String = "Choose value", showIndicator: Boolean = true,
    inlineAdjustmentEnabled: Boolean = true) {
    require(options.isNotEmpty())
    var dragging by remember { mutableStateOf(false) }
    var popupOpen by remember { mutableStateOf(false) }
    val currentIndex by rememberUpdatedState(selectedIndex.coerceIn(options.indices))
    val currentSelect by rememberUpdatedState(onSelect)
    val stepPixels = with(LocalDensity.current) { step.toPx() }
    val colors = ProtonTheme.colors
    val shape = RoundedCornerShape(8.dp)
    val (labelAlignment, labelPadding) = if (showIndicator) {
        Alignment.CenterStart to Modifier.padding(start = startPadding, end = 16.dp)
    } else Alignment.Center to Modifier
    Box(modifier.background(activeColor(dragging, colors.backgroundSecondary, Color.Transparent), shape)
        .border(1.dp, activeColor(dragging, colors.brandNorm, Color.Transparent), shape)
        .testTag("$tag-adjuster")
        .clickable { popupOpen = true }
        .then(if (inlineAdjustmentEnabled) Modifier.inlineChoiceGestures(options.size, stepPixels,
            { currentIndex }, { currentSelect(it) }, { dragging = it }) else Modifier.pointerInput(Unit) {
                // Cancel the click once a drag crosses touch slop, even on a non-scrolling screen.
                detectVerticalDragGestures { change, _ -> change.consume() }
            })
        .semantics(mergeDescendants = true) {
            if (inlineAdjustmentEnabled) {
                progressBarRangeInfo = ProgressBarRangeInfo(currentIndex.toFloat(), 0f..options.lastIndex.toFloat(),
                    (options.size - 2).coerceAtLeast(0))
                stateDescription = "Selected: ${choiceLabel(displayValue, options, currentIndex)}. Swipe up or down to change"
                setProgress { value -> currentSelect(value.toInt().coerceIn(options.indices)); true }
            }
        }, contentAlignment = labelAlignment) {
        BasicText(choiceLabel(displayValue, options, selectedIndex.coerceIn(options.indices)),
            Modifier.testTag(tag).then(labelPadding), style = ProtonTheme.typography.defaultNorm)
        WheelIndicator(showIndicator, activeColor(dragging, colors.iconAccent, colors.iconHint))
    }
    if (popupOpen) {
        SuiteChoicePopup(options, selectedIndex.coerceIn(options.indices), title, tag,
            onDismiss = { popupOpen = false }, onConfirm = { chosen ->
                currentSelect(chosen)
                popupOpen = false
            })
    }
}

@Composable
private fun BoxScope.WheelIndicator(visible: Boolean, color: Color) {
    if (!visible) return
    Canvas(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(8.dp, 14.dp)) {
        val stroke = 1.2.dp.toPx()
        val mid = size.width / 2
        drawLine(color, Offset(0f, 5.dp.toPx()), Offset(mid, 1.dp.toPx()), stroke, StrokeCap.Round)
        drawLine(color, Offset(mid, 1.dp.toPx()), Offset(size.width, 5.dp.toPx()), stroke, StrokeCap.Round)
        drawLine(color, Offset(0f, 9.dp.toPx()), Offset(mid, 13.dp.toPx()), stroke, StrokeCap.Round)
        drawLine(color, Offset(mid, 13.dp.toPx()), Offset(size.width, 9.dp.toPx()), stroke, StrokeCap.Round)
    }
}

/** Scrollable choice dialog for callers that supply their own trigger. */
@Composable
fun SuiteChoicePopup(options: List<String>, selectedIndex: Int, title: String, tag: String,
    onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val chosen by remember(list, selectedIndex) { derivedStateOf {
        val layout = list.layoutInfo
        val center = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
        layout.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }?.index ?: selectedIndex
    } }
    val colors = ProtonTheme.colors
    // A wrapping Android dialog can measure taller than its visible window.
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp.dp - 32.dp).coerceAtLeast(0.dp)
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.width(280.dp).heightIn(max = maxDialogHeight).background(colors.backgroundNorm, RoundedCornerShape(12.dp))
            .padding(16.dp).testTag("$tag-popup")) {
            Text(title, color = colors.textNorm, style = ProtonTheme.typography.defaultStrongNorm)
            Spacer(Modifier.height(12.dp))
            BoxWithConstraints(Modifier.weight(1f, fill = false).heightIn(max = 240.dp)) {
                val rowHeight = 48.dp
                val edgePadding = ((maxHeight - rowHeight) / 2).coerceAtLeast(0.dp)
                LazyColumn(Modifier.fillMaxWidth().height(maxHeight).testTag("$tag-popup-list"),
                    state = list, contentPadding = PaddingValues(vertical = edgePadding),
                    flingBehavior = rememberSnapFlingBehavior(lazyListState = list)) {
                    itemsIndexed(options) { index, label ->
                        Box(Modifier.fillMaxWidth().height(rowHeight)
                            .background(activeColor(chosen == index, colors.backgroundSecondary, Color.Transparent),
                                RoundedCornerShape(8.dp))
                            .selectable(selected = chosen == index, role = Role.RadioButton) { onConfirm(index) }
                            .testTag("$tag-popup-item-$index")
                            .padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                            Text(label, color = activeColor(chosen == index, colors.textAccent, colors.textNorm),
                                style = ProtonTheme.typography.defaultNorm)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SuiteTextAction("Cancel", onDismiss, Modifier.testTag("$tag-popup-cancel"), emphasized = false)
                SuiteTextAction("Select", { onConfirm(chosen) }, Modifier.testTag("$tag-popup-confirm"))
            }
        }
    }
}
