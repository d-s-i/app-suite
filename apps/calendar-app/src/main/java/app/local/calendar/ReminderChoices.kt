package app.local.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.suite.design.SuiteColors
import app.suite.design.SuiteIconButton
import app.suite.design.SuiteIcons
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.defaultNorm
import me.proton.core.compose.theme.defaultStrongNorm

@Composable
internal fun EditorReminderSummary(selected: Set<ReminderDelay>, onOpen: () -> Unit) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        FormIcon(R.drawable.ic_reminder_outline, "event-reminder-icon")
        Column {
            EventButton("Add reminder", "event-reminders", onOpen)
            if (selected.isNotEmpty()) {
                Column(Modifier.padding(start = 12.dp, bottom = 8.dp).testTag("event-reminder-list")) {
                    ReminderDelay.entries.filter { it in selected }.forEach { delay ->
                        BasicText("${delay.label} before", Modifier.padding(vertical = 3.dp),
                            style = ProtonTheme.typography.defaultNorm.copy(color = colors.Ink))
                    }
                }
            }
        }
    }
}

@Composable
internal fun EditorReminderPicker(open: Boolean, draft: EventEditorState, onClose: () -> Unit) {
    if (open) ReminderChoices(draft, draft.repeatUnit.value != "none", onClose)
}

@Composable
internal fun ReminderChoices(draft: EventEditorState, entireSeries: Boolean, onClose: () -> Unit) {
    val colors = SuiteColors.current()
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(colors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing).testTag("reminder-choices")) {
            ReminderToolbar(entireSeries, onClose)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
                ReminderDelay.entries.forEach { delay ->
                    ReminderOption(delay, delay in draft.reminders.value) { draft.selectReminder(delay, it) }
                }
                ReminderAccessNotice()
            }
        }
    }
}

@Composable
private fun ReminderToolbar(entireSeries: Boolean, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        SuiteIconButton(SuiteIcons.Back, "Back", onClose)
        BasicText(if (entireSeries) "Reminders for the entire series" else "Reminders",
            Modifier.weight(1f).padding(horizontal = 8.dp),
            style = ProtonTheme.typography.defaultStrongNorm.copy(color = SuiteColors.current().Ink))
        EventButton("Done", "reminder-done", onClose)
    }
}

@Composable
private fun ReminderOption(delay: ReminderDelay, selected: Boolean, onSelect: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .testTag("reminder-${delay.name}").toggleable(selected, role = Role.Checkbox, onValueChange = onSelect)
        .padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        ReminderSelectionIndicator(selected)
        BasicText("${delay.label} before", Modifier.padding(start = 16.dp),
            style = ProtonTheme.typography.defaultNorm.copy(color = SuiteColors.current().Ink))
    }
}

@Composable
private fun ReminderSelectionIndicator(selected: Boolean) {
    val colors = SuiteColors.current()
    val (ring, dotAlpha) = if (selected) colors.Accent to 1f else colors.Muted to 0f
    Canvas(Modifier.size(20.dp)) {
        drawCircle(ring, radius = 8.dp.toPx(), style = Stroke(1.5.dp.toPx()))
        drawCircle(ring, radius = 4.dp.toPx(), alpha = dotAlpha)
    }
}

@Composable
private fun ReminderAccessNotice() {
    val access = reminderAccessForNotice()
    val reason = access.unavailableReason ?: return
    val context = androidx.compose.ui.platform.LocalContext.current
    BasicText("Reminder delivery is unavailable: $reason.", Modifier.padding(top = 12.dp),
        style = ProtonTheme.typography.defaultNorm.copy(color = SuiteColors.current().Ink))
    EventButton("Open Android settings", "reminder-settings") { AndroidReminders.settings(context, access) }
}

@Composable
private fun reminderAccessForNotice() = LocalReminderAccess.current ?: ReminderAccess.Ready
