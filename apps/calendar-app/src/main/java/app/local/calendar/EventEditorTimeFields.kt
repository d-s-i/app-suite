package app.local.calendar

import app.suite.design.SuiteColors
import app.suite.design.SuiteIcons
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.util.Locale

internal fun requestedTime(allDay: Boolean, time: String): String? = if (allDay) null else time
internal fun startAdjustmentSuffix(repeatUnit: String, hour: String): String =
    if (repeatUnit == "none") "" else "; recurrence clock remains $hour"
internal fun switchKnobX(allDay: Boolean, width: Float, radius: Float, inset: Float): Float =
    if (allDay) width - radius - inset else radius + inset
private fun switchFill(allDay: Boolean, accent: Color, muted: Color): Color = if (allDay) accent else muted

@Composable
internal fun EditorAllDayToggle(draft: EventEditorState, zone: String, clearError: () -> Unit) {
    val colors = SuiteColors.current()
    val allDay = draft.allDay.value
    Row(Modifier.fillMaxWidth().padding(top = 28.dp).toggleable(allDay, role = Role.Switch, onValueChange = {
        draft.setAllDay(it, zone)
        clearError()
    }).testTag("event-all-day-switch").semantics { contentDescription = "All day" },
        verticalAlignment = Alignment.CenterVertically) {
        FormIcon(SuiteIcons.Clock, "event-all-day-icon")
        BasicText("All day", Modifier.weight(1f), style = TextStyle(color = colors.Ink, fontSize = 16.sp))
        Box(Modifier.size(42.dp, 24.dp).drawBehind {
            drawRoundRect(switchFill(allDay, colors.Accent, colors.Muted), cornerRadius = CornerRadius(size.height / 2))
            val radius = 9.dp.toPx()
            drawCircle(colors.OnAccent, radius,
                Offset(switchKnobX(allDay, size.width, radius, 3.dp.toPx()), size.height / 2))
        })
    }
}

@Composable
internal fun EditorDateRows(draft: EventEditorState, zone: String, locale: Locale, today: LocalDate,
    pickDate: (String, (String) -> Unit) -> Unit, requestTime: (String) -> Unit) {
    Spacer(Modifier.height(8.dp))
    EventDateTimeRow("Start", draft.startDate.value, { draft.changeStartDate(it, zone) }, "event-date",
        { pickDate(draft.startDate.value) { draft.changeStartDate(it, zone) } },
        requestedTime(draft.allDay.value, draft.startHour.value), { draft.changeStartHour(it, zone) },
        "event-hour", { requestTime("start") }, locale, today)
    EventDateTimeRow("End", draft.endDate.value, draft::changeEndDate, "event-end-date",
        { pickDate(draft.endDate.value, draft::changeEndDate) },
        requestedTime(draft.allDay.value, draft.endHour.value), draft::changeEndHour,
        "event-end-hour", { requestTime("end") }, locale, today)
}

@Composable
internal fun EditorTimeHints(draft: EventEditorState, zone: String) {
    val resolution = if (draft.allDay.value) null else eventResolution(draft.startDate.value,
        draft.startHour.value, draft.endDate.value, draft.endHour.value, zone)
    AdjustmentHint(resolution?.adjustedStart?.let { shifted ->
        "Start adjusted to $shifted in $zone${startAdjustmentSuffix(draft.repeatUnit.value, draft.startHour.value)}"
    }, "event-start-adjustment")
    AdjustmentHint(resolution?.adjustedEnd?.let { shifted ->
        "End adjusted to $shifted after the spring gap in $zone"
    }, "event-end-adjustment")
    FoldEndHint(resolution?.secondFoldEnd == true, draft.endHour.value, draft.startHour.value, zone)
}

@Composable
private fun AdjustmentHint(text: String?, tag: String) {
    val colors = SuiteColors.current()
    if (text != null) BasicText(text, Modifier.padding(start = 40.dp, bottom = 8.dp).testTag(tag),
        style = TextStyle(color = colors.Muted, fontSize = 13.sp))
}

@Composable
private fun FoldEndHint(secondFold: Boolean, endHour: String, startHour: String, zone: String) {
    val colors = SuiteColors.current()
    if (secondFold) BasicText("End uses the second $endHour after the first $startHour start in $zone",
        Modifier.padding(start = 40.dp, bottom = 8.dp).testTag("event-end-adjustment"),
        style = TextStyle(color = colors.Muted, fontSize = 13.sp))
}

@Composable
internal fun EditorOriginZone(allDay: Boolean, zone: String) {
    val colors = SuiteColors.current()
    if (!allDay) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            FormIcon(SuiteIcons.Earth, "event-zone-icon")
            BasicText("Time zone: $zone", Modifier.testTag("event-zone"),
                style = TextStyle(color = colors.Ink, fontSize = 16.sp))
        }
        EventDivider()
    }
}
