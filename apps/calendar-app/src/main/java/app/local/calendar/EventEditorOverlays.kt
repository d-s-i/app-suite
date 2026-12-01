package app.local.calendar

import app.suite.design.SuiteColors
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
internal fun EditorDiscardPrompt(show: Boolean, onContinue: () -> Unit, onDiscard: () -> Unit) {
    if (!show) return
    val colors = SuiteColors.current()
    Dialog(onDismissRequest = onContinue) {
        Column(Modifier.background(colors.Background).padding(20.dp).testTag("unsaved-event-warning")) {
            BasicText("Your changes were not saved. Discard them or continue editing?", style = TextStyle(color = colors.Ink))
            EventButton("Continue editing", "unsaved-event-continue", onContinue)
            EventButton("Discard changes", "unsaved-event-discard", onDiscard)
        }
    }
}

@Composable
internal fun EditorDialPrompt(target: String?, startHour: String, endHour: String,
    onDismiss: () -> Unit, onConfirm: (String, LocalTime) -> Unit) {
    if (target != null) EventTimeDial(initialDialTime(target, startHour, endHour), onDismiss = onDismiss,
        onConfirm = { onConfirm(target, it) })
}
