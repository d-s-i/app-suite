package app.local.calendar

import org.junit.Assert.*
import org.junit.Test

class EventEditorTimeFieldsTest {
    @Test fun allDayHidesRequestedTimeWithoutChangingTheDraftClock() {
        assertNull(requestedTime(true, "09:30"))
        assertEquals("09:30", requestedTime(false, "09:30"))
        assertEquals("", startAdjustmentSuffix("none", "02:30"))
        assertEquals("; recurrence clock remains 02:30", startAdjustmentSuffix("days", "02:30"))
    }

    @Test fun switchKnobKeepsItsOriginalInsetAtBothEnds() {
        assertEquals(12f, switchKnobX(false, 42f, 9f, 3f), 0.001f)
        assertEquals(30f, switchKnobX(true, 42f, 9f, 3f), 0.001f)
    }
}
