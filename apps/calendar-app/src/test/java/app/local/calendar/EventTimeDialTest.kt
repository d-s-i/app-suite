package app.local.calendar

import org.junit.Assert.*
import org.junit.Test

class EventTimeDialTest {
    @Test fun minuteInputAllowsPartialNumbersButNotInvalidHoursOrCharacters() {
        for (valid in listOf("", "0", "5", "00", "09", "59"))
            assertTrue(valid, minuteInputAllowed(valid))
        for (invalid in listOf("60", "99", "123", "-1", "a", " 5"))
            assertFalse(invalid, minuteInputAllowed(invalid))
    }

    @Test fun dialPositionsKeepTheSameCardinalPlacements() {
        val right = dialPosition(index = 3, radius = 40f, diameter = 100f, target = 10f)
        assertEquals(85f, right.first, 0.001f)
        assertEquals(45f, right.second, 0.001f)
        val top = dialPosition(index = 0, radius = 40f, diameter = 100f, target = 10f)
        assertEquals(45f, top.first, 0.001f)
        assertEquals(5f, top.second, 0.001f)
    }
}
