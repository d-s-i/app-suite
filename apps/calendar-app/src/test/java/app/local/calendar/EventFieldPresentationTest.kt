package app.local.calendar

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.*
import org.junit.Test

class EventFieldPresentationTest {
    @Test fun titleAndDescriptionUseHintsWithoutOneLineOrDividers() {
        val title = eventFieldPresentation("event-title", emphasized = true, displayed = false, value = "")
        assertTrue(title.hint)
        assertTrue(title.showHint)
        assertFalse(title.showLabel)
        assertFalse(title.showDivider)
        assertFalse(title.singleLine)
        assertEquals(20.sp, title.fontSize)
        assertEquals(20.sp, title.hintSize)
        assertEquals(4.dp, title.verticalPadding)
        assertEquals(6.dp, title.horizontalPadding)
        val description = eventFieldPresentation("event-description", false, false, "Text")
        assertTrue(description.hint)
        assertFalse(description.showHint)
        assertEquals(70.dp, description.minHeight)
        assertEquals(16.sp, description.fontSize)
        assertFalse(description.singleLine)
    }

    @Test fun readableDatesAndHoursKeepTheirOriginalAlignmentAndLines() {
        val date = eventFieldPresentation("event-date", false, true, "2027-02-06")
        assertFalse(date.timeAction)
        assertFalse(date.showLabel)
        assertFalse(date.showDivider)
        assertFalse(date.singleLine)
        assertEquals(48.dp, date.minHeight)
        assertEquals(14.sp, date.fontSize)
        val endDate = eventFieldPresentation("event-end-date", false, true, "2027-02-06")
        assertFalse(endDate.singleLine)
        for (tag in listOf("event-hour", "event-end-hour")) {
            val hour = eventFieldPresentation(tag, false, true, "09:30")
            assertTrue(hour.timeAction)
            assertTrue(hour.singleLine)
            assertEquals(14.sp, hour.fontSize)
        }
    }

    @Test fun ordinaryTextFieldsRetainLabelDividerAndStandardPadding() {
        val field = eventFieldPresentation("other-field", false, false, "value")
        assertTrue(field.showLabel)
        assertTrue(field.showDivider)
        assertFalse(field.showHint)
        assertTrue(field.singleLine)
        assertEquals(16.sp, field.fontSize)
        assertEquals(12.dp, field.verticalPadding)
        assertEquals(2.dp, field.horizontalPadding)
    }
}
