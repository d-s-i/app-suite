package app.local.calendar

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class EventEditorOverlaysTest {
    @Test fun headingKeepsCreationAndEditingLabels() {
        assertEquals("New event", editorHeading(null))
        assertEquals("Edit event", editorHeading(CalendarEvent(title = "Dentist", date = LocalDate.parse("2027-02-06"))))
    }

    @Test fun timeDialRetainsSavedValuesAndInvalidInputFallback() {
        assertEquals(LocalTime.of(15, 45), initialDialTime("start", "15:45", "17:00"))
        assertEquals(LocalTime.of(17, 0), initialDialTime("end", "15:45", "17:00"))
        assertEquals(LocalTime.of(8, 0), initialDialTime("start", "invalid", "17:00"))
    }
}
