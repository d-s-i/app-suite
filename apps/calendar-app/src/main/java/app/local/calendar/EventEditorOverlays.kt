package app.local.calendar

import app.suite.design.SuiteColors
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import java.time.LocalTime

internal fun editorHeading(existing: CalendarEvent?): String = if (existing == null) "New event" else "Edit event"
internal fun initialDialTime(target: String, startHour: String, endHour: String): LocalTime =
    runCatching { LocalTime.parse(if (target == "start") startHour else endHour) }
        .getOrDefault(LocalTime.of(8, 0))

@Composable
internal fun EditorError(error: String) {
    if (error.isNotEmpty()) BasicText(error, Modifier.padding(top = 10.dp).testTag("event-error"),
        style = TextStyle(color = SuiteColors.current().Error))
}

@Composable
internal fun EditorResetPrompt(pendingReset: CalendarEvent?, onConfirm: (CalendarEvent) -> Unit,
    onCancel: () -> Unit) {
    if (pendingReset != null) EventResetWarning(onConfirm = { onConfirm(pendingReset) }, onCancel = onCancel)
}

@Composable
internal fun EditorDialPrompt(target: String?, startHour: String, endHour: String,
    onDismiss: () -> Unit, onConfirm: (String, LocalTime) -> Unit) {
    if (target != null) EventTimeDial(initialDialTime(target, startHour, endHour), onDismiss = onDismiss,
        onConfirm = { onConfirm(target, it) })
}
