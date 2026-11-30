package app.local.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test

class MonthlyChoicesTest {
    @Test fun recurrenceUnitIndexRetainsTheExistingSelectorOrder() {
        assertEquals(0, recurrenceUnitIndex("days"))
        assertEquals(1, recurrenceUnitIndex("weeks"))
        assertEquals(2, recurrenceUnitIndex("months"))
    }

    @Test fun ordinalPositionsRetainLastAndNumberedWeekdays() {
        assertEquals(0, ordinalIndex(1))
        assertEquals(4, ordinalIndex(5))
        assertEquals(5, ordinalIndex(-1))
        assertEquals(1, ordinalFromIndex(0))
        assertEquals(5, ordinalFromIndex(4))
        assertEquals(-1, ordinalFromIndex(5))
    }

    @Test fun patternChoiceStartsFromTheDateWithoutChangingExistingTargets() {
        val date = LocalDate.parse("2027-02-06")
        val day = MonthlyTarget(dayOfMonth = 6)
        val weekday = MonthlyTarget(ordinal = 1, weekday = DayOfWeek.SATURDAY)
        assertEquals(day, patternTarget(0, date))
        assertEquals(weekday, patternTarget(1, date))
        assertEquals(0, patternIndex(day))
        assertEquals(1, patternIndex(weekday))
        assertEquals(116.dp, patternWidth(false))
        assertEquals(180.dp, patternWidth(true))
    }
}
