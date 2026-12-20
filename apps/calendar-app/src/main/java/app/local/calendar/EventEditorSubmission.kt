package app.local.calendar

internal sealed interface EditorSubmission {
    data class Error(val message: String) : EditorSubmission
    data class Reset(val event: CalendarEvent) : EditorSubmission
    data class Ready(val event: CalendarEvent) : EditorSubmission
}

/** Build a candidate without mutating the editor or persistent events. */
internal fun EventEditorState.prepareSubmission(zone: String, existing: CalendarEvent?,
    requiresReset: (CalendarEvent) -> Boolean): EditorSubmission {
    val event = validateEvent(title.value, startDate.value, allDay.value, startHour.value,
        description.value, zone, endDate.value, if (allDay.value) null else endHour.value)
        ?: return EditorSubmission.Error(invalidEventMessage(title.value, startDate.value, endDate.value,
            allDay.value, startHour.value))
    val candidate = editorCandidate(event, repeatUnit.value, repeatInterval.value, monthlyTarget.value, existing)
        ?.copy(reminders = reminders.value) ?: return EditorSubmission.Error("Check recurrence interval")
    return if (requiresReset(candidate)) EditorSubmission.Reset(candidate) else EditorSubmission.Ready(candidate)
}

/** Route the existing retry/reset contract; a successful Save does not clear prior draft errors. */
internal fun commitEditorSubmission(result: EditorSubmission, onSave: (CalendarEvent, Boolean) -> Boolean,
    onError: (String) -> Unit, onReset: (CalendarEvent) -> Unit) {
    when (result) {
        is EditorSubmission.Error -> onError(result.message)
        is EditorSubmission.Reset -> onReset(result.event)
        is EditorSubmission.Ready -> if (!onSave(result.event, false)) onError("Could not save event. Please retry.")
    }
}
