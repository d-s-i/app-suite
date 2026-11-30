package app.local.calendar

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Editor-only presentation decisions; no Android view or Compose state belongs here. */
internal data class EventFieldPresentation(
    val hint: Boolean,
    val timeAction: Boolean,
    val showLabel: Boolean,
    val showDivider: Boolean,
    val showHint: Boolean,
    val singleLine: Boolean,
    val minHeight: Dp,
    val fontSize: TextUnit,
    val hintSize: TextUnit,
    val verticalPadding: Dp,
    val horizontalPadding: Dp,
)

private fun isTimeField(tag: String): Boolean = tag in setOf("event-hour", "event-end-hour")
private fun fieldMinHeight(hint: Boolean): Dp = if (hint) 70.dp else 48.dp
private fun fieldFontSize(emphasized: Boolean, displayed: Boolean): TextUnit =
    if (emphasized) 20.sp else if (displayed) 14.sp else 16.sp
private fun fieldHintSize(emphasized: Boolean): TextUnit = if (emphasized) 20.sp else 16.sp
private fun fieldPadding(emphasized: Boolean): Pair<Dp, Dp> =
    if (emphasized) 4.dp to 6.dp else 12.dp to 2.dp

internal fun eventFieldPresentation(tag: String, emphasized: Boolean, displayed: Boolean, value: String): EventFieldPresentation {
    val hint = emphasized || tag == "event-description"
    val (vertical, horizontal) = fieldPadding(emphasized)
    return EventFieldPresentation(
        hint = hint,
        timeAction = isTimeField(tag),
        showLabel = !hint && !displayed,
        showDivider = !displayed && !emphasized && !hint,
        showHint = hint && value.isEmpty(),
        singleLine = tag !in setOf("event-title", "event-description", "event-date", "event-end-date"),
        minHeight = fieldMinHeight(hint),
        fontSize = fieldFontSize(emphasized, displayed),
        hintSize = fieldHintSize(emphasized),
        verticalPadding = vertical,
        horizontalPadding = horizontal,
    )
}
