package app.local.calendar

import app.suite.design.SuiteColors
import app.suite.design.SuiteIcons
import app.suite.design.SuiteWheelPicker
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.defaultNorm

internal fun toggledRepeatUnit(unit: String): String = if (unit == "none") "days" else "none"
internal fun repeatHeading(unit: String): String = if (unit == "none") "Does not repeat" else "Repeat"
internal fun boundedRepeatMaximum(unit: String): Int = if (unit == "days") 31 else 5
internal fun boundedRepeatTitle(unit: String): String =
    if (unit == "days") "Every how many days?" else "Every how many weeks?"
internal fun boundedRepeatIndex(interval: String, maximum: Int): Int =
    (interval.toIntOrNull() ?: 1).coerceIn(1, maximum) - 1
internal fun monthlyStartDate(value: String, fallback: LocalDate): LocalDate =
    runCatching { LocalDate.parse(value) }.getOrDefault(fallback)
internal fun stackedMonthControls(unit: String, fontScale: Float): Boolean =
    unit == "months" && fontScale >= 1.4f

@Composable
internal fun EditorRepeatFields(draft: EventEditorState, date: LocalDate) {
    RepeatToggle(draft)
    EventDivider()
    if (draft.repeatUnit.value != "none") RepeatControls(draft, date)
}

@Composable
private fun RepeatToggle(draft: EventEditorState) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("event-repeat-row")
        .clickable { draft.repeatUnit.value = toggledRepeatUnit(draft.repeatUnit.value) },
        verticalAlignment = Alignment.CenterVertically) {
        FormIcon(SuiteIcons.Repeat, "event-repeat-icon")
        BasicText(repeatHeading(draft.repeatUnit.value), Modifier.testTag("event-repeat"),
            style = TextStyle(color = colors.Ink, fontSize = 16.sp))
    }
}

@Composable
private fun RepeatControls(draft: EventEditorState, date: LocalDate) {
    val stacked = stackedMonthControls(draft.repeatUnit.value, LocalDensity.current.fontScale)
    Row(Modifier.fillMaxWidth().padding(start = 40.dp, top = 8.dp, bottom = 8.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.height(48.dp), contentAlignment = Alignment.CenterStart) {
            BasicText("Every", Modifier.testTag("event-repeat-every"), style = ProtonTheme.typography.defaultNorm)
        }
        RepeatInterval(draft)
        if (!stacked) RecurrenceUnitChoice(draft.repeatUnit.value, 96.dp, draft::changeRepeatUnit)
    }
    StackedUnitChoice(draft, stacked)
    MonthlyPatternIfRequired(draft, date, stacked)
    EventDivider()
}

@Composable
private fun RepeatInterval(draft: EventEditorState) {
    if (draft.repeatUnit.value == "months") MonthlyInterval(draft) else BoundedInterval(draft)
}

@Composable
private fun MonthlyInterval(draft: EventEditorState) {
    val interval = draft.repeatInterval.value
    BasicTextField(interval, { draft.repeatInterval.value = it },
        Modifier.width(64.dp).height(48.dp).background(SuiteColors.current().Soft, ProtonTheme.shapes.medium)
            .testTag("event-repeat-month-interval"),
        textStyle = ProtonTheme.typography.defaultNorm,
        cursorBrush = SolidColor(SuiteColors.current().Ink),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
        decorationBox = { field -> Box(Modifier.fillMaxSize().padding(start = 12.dp, end = 8.dp),
            contentAlignment = Alignment.CenterStart) { field() } })
}

@Composable
private fun BoundedInterval(draft: EventEditorState) {
    val unit = draft.repeatUnit.value
    val interval = draft.repeatInterval.value
    val maximum = boundedRepeatMaximum(unit)
    SuiteWheelPicker((1..maximum).map(Int::toString), boundedRepeatIndex(interval, maximum),
        onSelect = { draft.repeatInterval.value = (it + 1).toString() },
        tag = "event-repeat-interval", modifier = Modifier.width(64.dp).height(48.dp),
        displayValue = interval, title = boundedRepeatTitle(unit))
}

@Composable
private fun StackedUnitChoice(draft: EventEditorState, stacked: Boolean) {
    if (stacked) Row(Modifier.fillMaxWidth().padding(start = 40.dp, bottom = 8.dp)) {
        RecurrenceUnitChoice(draft.repeatUnit.value, 192.dp, draft::changeRepeatUnit)
    }
}

@Composable
private fun MonthlyPatternIfRequired(draft: EventEditorState, date: LocalDate, stacked: Boolean) {
    if (draft.repeatUnit.value == "months") {
        MonthlyPatternFields(draft.monthlyTarget.value, monthlyStartDate(draft.startDate.value, date), stacked) {
            draft.monthlyTarget.value = it
            draft.monthlyTargetTouched.value = true
        }
    }
}
