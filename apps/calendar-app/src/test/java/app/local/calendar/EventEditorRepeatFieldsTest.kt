package app.local.calendar

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class EventEditorRepeatFieldsTest {
    @Test fun repeatChoicesRetainBoundedValuesAndUnboundedMonthlyInput() {
        assertEquals("days", toggledRepeatUnit("none"))
        assertEquals("none", toggledRepeatUnit("weeks"))
        assertEquals("Does not repeat", repeatHeading("none"))
        assertEquals("Repeat", repeatHeading("months"))
        assertEquals(31, boundedRepeatMaximum("days"))
        assertEquals(5, boundedRepeatMaximum("weeks"))
        assertEquals("Every how many days?", boundedRepeatTitle("days"))
        assertEquals("Every how many weeks?", boundedRepeatTitle("weeks"))
        assertEquals(0, boundedRepeatIndex("invalid", 31))
        assertEquals(30, boundedRepeatIndex("99", 31))
        assertEquals(4, boundedRepeatIndex("5", 5))
    }

    @Test fun monthlySelectorUsesOriginalDateAndResponsiveBreakpoint() {
        val fallback = LocalDate.parse("2027-02-06")
        assertEquals(fallback, monthlyStartDate("bad", fallback))
        assertEquals(fallback.plusDays(1), monthlyStartDate("2027-02-07", fallback))
        assertFalse(stackedMonthControls("weeks", 2f))
        assertFalse(stackedMonthControls("months", 1.39f))
        assertTrue(stackedMonthControls("months", 1.4f))
    }
}
