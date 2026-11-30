package app.local.calendar

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class EventEditorSubmissionTest {
    private val date = LocalDate.parse("2027-02-06")

    @Test fun submissionDistinguishesValidationFailureResetAndReadyDraft() {
        val draft = EventEditorState(date, "UTC", null)
        assertEquals(EditorSubmission.Error("Title is required"), draft.prepareSubmission("UTC", null) { false })
        draft.title.value = "Dentist"
        draft.endHour.value = "08:00"
        assertEquals(EditorSubmission.Error("End must follow start; check dates and hours"),
            draft.prepareSubmission("UTC", null) { false })
        draft.endHour.value = "09:00"
        draft.repeatUnit.value = "weeks"
        draft.repeatInterval.value = "0"
        assertEquals(EditorSubmission.Error("Check recurrence interval"),
            draft.prepareSubmission("UTC", null) { false })
        draft.repeatInterval.value = "1"
        val reset = draft.prepareSubmission("UTC", null) { true }
        assertTrue(reset is EditorSubmission.Reset)
        val ready = draft.prepareSubmission("UTC", null) { false }
        assertTrue(ready is EditorSubmission.Ready)
        assertEquals("Dentist", (ready as EditorSubmission.Ready).event.title)
    }

    @Test fun submitAppliesOnlyTheMatchingOutcomeWithoutWeakeningRetryErrors() {
        val event = CalendarEvent(title = "Dentist", date = date)
        val errors = mutableListOf<String>()
        val resets = mutableListOf<CalendarEvent>()
        var calls = 0
        fun submit(result: EditorSubmission, succeeds: Boolean) = commitEditorSubmission(result,
            onSave = { saved, confirmed ->
                calls++
                assertEquals(event, saved)
                assertFalse(confirmed)
                succeeds
            }, onError = errors::add, onReset = resets::add)
        submit(EditorSubmission.Error("Title is required"), true)
        assertEquals(listOf("Title is required"), errors)
        assertEquals(0, calls)
        submit(EditorSubmission.Reset(event), true)
        assertEquals(listOf(event), resets)
        assertEquals(0, calls)
        submit(EditorSubmission.Ready(event), false)
        assertEquals("Could not save event. Please retry.", errors.last())
        submit(EditorSubmission.Ready(event), true)
        assertEquals(2, calls)
        assertEquals(2, errors.size)
    }
}
