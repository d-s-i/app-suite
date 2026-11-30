package app.local.calendar

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import app.suite.design.SuiteColors
import org.junit.Assert.*
import org.junit.Test

class CalendarScreenStateTest {
    private val first = LocalDate.parse("2027-02-06")

    @Test fun backKeepsDetailsEditorDrawerDayPriority() {
        val ui = CalendarScreenState(first)
        ui.view = CalendarView.Day
        ui.drawer = true
        ui.creating = true
        ui.details = CalendarEvent(title = "Course", date = first)
        assertTrue(ui.canGoBack())
        ui.back()
        assertNull(ui.details)
        assertTrue(ui.creating)
        ui.back()
        assertFalse(ui.creating)
        assertTrue(ui.drawer)
        ui.back()
        assertFalse(ui.drawer)
        ui.back()
        assertEquals(CalendarView.Month, ui.view)
        assertEquals(YearMonth.from(first), ui.month)
        assertFalse(ui.canGoBack())
    }

    @Test fun todayPagingAndHeaderNavigationKeepExistingPeriodSelection() {
        val ui = CalendarScreenState(first)
        ui.chooseDate(first.plusDays(1))
        assertEquals(CalendarView.Day, ui.view)
        ui.goToday(first)
        assertEquals(first, ui.selected)
        assertEquals(CalendarView.Day, ui.view)
        assertEquals(1, ui.todayRequest)
        ui.pageTimed(1)
        assertEquals(first.plusDays(1), ui.selected)
        ui.view = CalendarView.Month
        ui.pageMonth(1)
        assertEquals(YearMonth.of(2027, 3), ui.month)
        assertEquals(LocalDate.parse("2027-03-01"), ui.selected)
        ui.changeView(CalendarView.Week)
        assertEquals(CalendarView.Week, ui.view)
        assertFalse(ui.drawer)
    }

    @Test fun editorZoneAndDetailsRespectStoredOriginAndVisibleProjection() {
        val displayZone = ZoneId.of("Pacific/Honolulu")
        val timed = requireNotNull(validateEvent("Visit", first.toString(), false, "09:00", zone = "Europe/Paris"))
        assertEquals("Europe/Paris", editorZone(timed, displayZone))
        assertEquals("Pacific/Honolulu", editorZone(timed.copy(time = null), displayZone))
        assertEquals("Pacific/Honolulu", editorZone(null, displayZone))
        assertEquals(timed, currentDetails(null, timed))
        assertEquals(timed.copy(title = "Visible"), currentDetails(timed.copy(title = "Visible"), timed))
        assertEquals(SuiteColors.Accent, drawerColor(true, SuiteColors.Accent, SuiteColors.Ink))
        assertEquals(SuiteColors.Ink, drawerColor(false, SuiteColors.Accent, SuiteColors.Ink))
    }

    @Test fun overlayPriorityAndVisibleRangeKeepTheirExistingWindows() {
        val ui = CalendarScreenState(first)
        assertEquals(CalendarOverlay.None, ui.overlay())
        ui.drawer = true
        assertEquals(CalendarOverlay.Drawer, ui.overlay())
        ui.details = CalendarEvent(title = "Dentist", date = first)
        assertEquals(CalendarOverlay.Details, ui.overlay())
        ui.creating = true
        assertEquals(CalendarOverlay.Editor, ui.overlay())
        assertEquals(monthDates(YearMonth.from(first)).let { it.first() to it.last() },
            displayRange(CalendarView.Month, ui.month, ui.selected))
        assertEquals(weekDates(first).let { it.first() to it.last() },
            displayRange(CalendarView.Week, ui.month, ui.selected))
        assertEquals(first to first, displayRange(CalendarView.Day, ui.month, ui.selected))
    }
}
