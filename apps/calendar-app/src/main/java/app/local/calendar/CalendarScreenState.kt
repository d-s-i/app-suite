package app.local.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.YearMonth

internal enum class CalendarOverlay { None, Drawer, Details, Editor }

/** Navigation and sheet lifetimes stay in Calendar; no SQLite or Android Context enters this policy. */
internal class CalendarScreenState(today: LocalDate) {
    var selected by mutableStateOf(today)
    var month by mutableStateOf(YearMonth.from(today))
    var view by mutableStateOf(CalendarView.Month)
    var drawer by mutableStateOf(false)
    var todayRequest by mutableIntStateOf(0)
    var creating by mutableStateOf(false)
    var editingEvent by mutableStateOf<CalendarEvent?>(null)
    var editingScope by mutableStateOf<EditScope?>(null)
    var details by mutableStateOf<CalendarEvent?>(null)

    fun canGoBack(): Boolean = creating || details != null || drawer || view == CalendarView.Day

    fun back() {
        if (details != null) details = null
        else if (creating) { creating = false; editingEvent = null; editingScope = null }
        else if (drawer) drawer = false
        else { month = YearMonth.from(selected); view = CalendarView.Month }
    }

    fun chooseDate(date: LocalDate) { selected = date; month = YearMonth.from(date); view = CalendarView.Day }
    fun goToday(today: LocalDate) { selected = today; month = YearMonth.from(today); todayRequest++ }
    fun pageMonth(direction: Int) {
        month = YearMonth.from(movePeriod(month.atDay(1), CalendarView.Month, direction))
        selected = month.atDay(1)
    }
    fun pageTimed(direction: Int) {
        selected = movePeriod(selected, view, direction)
        month = YearMonth.from(selected)
    }
    fun changeView(item: CalendarView) { view = item; month = YearMonth.from(selected); drawer = false }
    fun cancelEditor() { creating = false; editingEvent = null; editingScope = null }
    fun openEdit(scope: EditScope, events: List<CalendarEvent>) {
        val chosen = requireNotNull(details)
        editingScope = scope
        editingEvent = draftForEdit(chosen, scope, events)
        details = null
        creating = true
    }
    fun overlay(): CalendarOverlay = when {
        creating -> CalendarOverlay.Editor
        details != null -> CalendarOverlay.Details
        drawer -> CalendarOverlay.Drawer
        else -> CalendarOverlay.None
    }
}

internal fun displayRange(view: CalendarView, month: YearMonth, selected: LocalDate): Pair<LocalDate, LocalDate> =
    when (view) {
        CalendarView.Month -> monthDates(month).let { it.first() to it.last() }
        CalendarView.Week -> weekDates(selected).let { it.first() to it.last() }
        CalendarView.Day -> selected to selected
    }
