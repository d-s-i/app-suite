package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class EventEditorStateTest {
    private val first = LocalDate.parse("2027-02-06")

    @Test fun initialDraftAndStartEditsKeepTheOneHourProposalUntilTheEndIsEdited() {
        val draft = EventEditorState(first, "UTC", null)
        assertEquals("", draft.title.value)
        assertEquals("08:00", draft.startHour.value)
        assertEquals("09:00", draft.endHour.value)
        draft.changeStartHour("23:30", "UTC")
        assertEquals("2027-02-07", draft.endDate.value)
        assertEquals("00:30", draft.endHour.value)
        draft.changeEndHour("01:15")
        draft.changeStartDate("2027-02-07", "UTC")
        assertEquals("01:15", draft.endHour.value)
        assertEquals("2027-02-07", draft.endDate.value)
        assertEquals(MonthlyTarget(dayOfMonth = 7), draft.monthlyTarget.value)
    }

    @Test fun allDaySwitchKeepsAnEditedEndButRestoresTheAutomaticTimedProposal() {
        val draft = EventEditorState(first, "UTC", null)
        draft.setAllDay(true, "UTC")
        assertTrue(draft.allDay.value)
        assertEquals(first.toString(), draft.endDate.value)
        draft.setAllDay(false, "UTC")
        assertFalse(draft.allDay.value)
        assertEquals("09:00", draft.endHour.value)
        draft.changeEndDate("2027-02-08")
        draft.setAllDay(true, "UTC")
        assertEquals("2027-02-08", draft.endDate.value)
    }

    @Test fun dialConfirmationUpdatesOnlyTheChosenHour() {
        val draft = EventEditorState(first, "UTC", null)
        draft.chooseDialTime("start", LocalTime.of(15, 45), "UTC")
        assertEquals("15:45", draft.startHour.value)
        assertEquals("16:45", draft.endHour.value)
        draft.chooseDialTime("end", LocalTime.of(17, 30), "UTC")
        assertEquals("15:45", draft.startHour.value)
        assertEquals("17:30", draft.endHour.value)
    }

    @Test fun savedMonthlyChoiceAndLegacyBoundsRemainPartOfTheDraft() {
        val rule = RecurrenceRule(RecurrenceUnit.Months, 1, count = 3,
            monthTarget = MonthlyTarget(dayOfMonth = 31))
        val existing = CalendarEvent(id = 42, title = "Course", date = first, recurrence = rule)
        val draft = EventEditorState(first, "UTC", existing)
        assertTrue(draft.allDay.value)
        assertTrue(draft.endEdited.value)
        assertEquals("months", draft.repeatUnit.value)
        draft.changeStartDate("2027-02-08", "UTC")
        assertEquals(MonthlyTarget(dayOfMonth = 31), draft.monthlyTarget.value)
        draft.repeatInterval.value = "99"
        draft.changeRepeatUnit(0)
        assertEquals("31", draft.repeatInterval.value)
    }
}
