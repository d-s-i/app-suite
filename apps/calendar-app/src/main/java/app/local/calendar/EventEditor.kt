package app.local.calendar

import app.suite.design.SuiteColors
import app.suite.design.SuiteIcons
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.subheadlineNorm
import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime

@Composable
internal fun EventEditor(date: LocalDate, zone: String, locale: java.util.Locale, today: LocalDate,
    onCancel: () -> Unit, onSave: (CalendarEvent, Boolean) -> Boolean,
    existing: CalendarEvent? = null, requiresReset: (CalendarEvent) -> Boolean = { false }) {
    val CalendarColors = SuiteColors.current()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val draft = remember(existing?.id) { EventEditorState(date, zone, existing) }
    var title by draft.title
    var description by draft.description
    var startHour by draft.startHour
    var endHour by draft.endHour
    var error by remember { mutableStateOf("") }
    var pendingReset by remember(existing?.id) { mutableStateOf<CalendarEvent?>(null) }
    var timeTarget by remember { mutableStateOf<String?>(null) }
    var choosingReminders by remember(existing?.id) { mutableStateOf(false) }
    var failedWrite by remember(existing?.id) { mutableStateOf(false) }
    var warnBeforeDiscard by remember(existing?.id) { mutableStateOf(false) }
    fun requestClose() { if (failedWrite) warnBeforeDiscard = true else onCancel() }
    fun saveCandidate(candidate: CalendarEvent, confirmed: Boolean): Boolean =
        onSave(candidate, confirmed).also { failedWrite = !it }
    BackHandler(onBack = ::requestClose)

    fun pickDate(value: String, onChange: (String) -> Unit) {
        val initial = runCatching { LocalDate.parse(value) }.getOrDefault(date)
        DatePickerDialog(context, { _, year, month, day -> onChange(LocalDate.of(year, month + 1, day).toString()) },
            initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
    }
    fun save() {
        focus.clearFocus()
        commitEditorSubmission(draft.prepareSubmission(zone, existing, requiresReset), ::saveCandidate,
            onError = { error = it }, onReset = { pendingReset = it })
    }

    Column(Modifier.fillMaxSize().background(CalendarColors.Background).verticalScroll(rememberScrollState()).padding(20.dp).testTag("event-editor")) {
        Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            EventButton("×", "event-close", ::requestClose)
            BasicText(editorHeading(existing), Modifier.weight(1f), style = ProtonTheme.typography.subheadlineNorm)
            EventButton("Save", "event-save", ::save)
        }
        Spacer(Modifier.height(24.dp))
        EventField("Add a title", title, { title = it }, "event-title", Modifier.padding(start = 40.dp), emphasized = true)
        EditorAllDayToggle(draft, zone) { error = "" }
        EditorDateRows(draft, zone, locale, today, ::pickDate) { timeTarget = it }
        EditorTimeHints(draft, zone)
        EditorOriginZone(draft.allDay.value, zone)
        EditorRepeatFields(draft, date)
        EditorReminderSummary(draft.reminders.value) { choosingReminders = true }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            FormIcon(SuiteIcons.Description, "event-description-icon")
            EventField("Description", description, { description = it }, "event-description", Modifier.weight(1f))
        }
        EditorError(error)
        EventButton("Cancel", "event-cancel", ::requestClose)
    }
    EditorReminderPicker(choosingReminders, draft) { choosingReminders = false }
    EditorDiscardPrompt(warnBeforeDiscard, onContinue = { warnBeforeDiscard = false }, onDiscard = onCancel)
    EditorResetPrompt(pendingReset, onConfirm = { candidate ->
        if (!saveCandidate(candidate, true)) error = "Could not save event. Please retry."
    }, onCancel = { pendingReset = null })
    EditorDialPrompt(timeTarget, startHour, endHour, onDismiss = { timeTarget = null },
        onConfirm = { target, chosen -> draft.chooseDialTime(target, chosen, zone); timeTarget = null })
}
