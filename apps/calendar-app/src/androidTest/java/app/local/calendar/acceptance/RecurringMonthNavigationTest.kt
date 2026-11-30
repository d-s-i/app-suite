package app.local.calendar.acceptance

import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import app.local.calendar.CalendarApp
import app.local.calendar.CalendarEnvironment
import app.local.calendar.LocalEvents
import app.local.calendar.MainActivity
import app.local.calendar.RecurrenceRule
import app.local.calendar.RecurrenceUnit
import app.local.calendar.CalendarEvent
import app.local.calendar.occurrencesIn
import app.suite.design.SuiteColors
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** A real touch on a populated date number must navigate, not open a neighbouring event. */
class RecurringMonthNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun multidayEventUsesOneColoredBarAcrossDatesAndOpensFromItsFarEnd() {
        val start = LocalDate.of(2027, 2, 1)
        val end = start.plusDays(2)
        val zone = ZoneId.of("UTC")
        val environment = CalendarEnvironment(Clock.fixed(start.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        var eventId = 0L
        ui.activityRule.scenario.onActivity { activity ->
            val store = LocalEvents(activity, "month-band-${System.nanoTime()}.db")
            eventId = store.save(CalendarEvent(title = "Trip", date = start, endDate = end))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("view-Month").assertExists()
        val bar = ui.onNodeWithTag("month-bar-$eventId-$start", useUnmergedTree = true)
        val rect = bar.fetchSemanticsNode().boundsInRoot
        val first = ui.onNodeWithTag("date-$start", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val last = ui.onNodeWithTag("date-$end", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("The bar covers all three occupied dates", rect.left <= first.center.x && rect.right >= last.center.x)
        assertEquals("One visible title per weekly bar", 1,
            ui.onAllNodesWithTag("month-event-title", useUnmergedTree = true).fetchSemanticsNodes().count {
                it.config[SemanticsProperties.Text].joinToString("") == "Trip"
            })
        val pixels = bar.captureToImage().toPixelMap()
        assertEquals("Fixed brand calendar color", SuiteColors.Accent.toArgb(),
            pixels[pixels.width - 5, pixels.height / 2].toArgb())
        bar.performTouchInput { click(Offset(last.center.x - rect.left, rect.height / 2)) }
        ui.onNodeWithTag("details-title").assertTextEquals("Trip")
        ui.onNodeWithTag("details-date")
            .assertTextEquals("Monday 1 February 2027 – Wednesday 3 February 2027")
        ui.onNodeWithTag("details-time").assertTextEquals("All day")
    }

    @Test fun weekAllDayEventsSpanOnlyTheirOccupiedDateColumnsAndOpenAtFarEnd() {
        val monday = LocalDate.of(2027, 2, 1)
        val wednesday = monday.plusDays(2)
        val thursday = monday.plusDays(3)
        val friday = monday.plusDays(4)
        val zone = ZoneId.of("UTC")
        val environment = CalendarEnvironment(Clock.fixed(monday.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        var tripId = 0L
        var meetingId = 0L
        ui.activityRule.scenario.onActivity { activity ->
            val store = LocalEvents(activity, "week-all-day-${System.nanoTime()}.db")
            tripId = store.save(CalendarEvent(title = "Trip", date = monday, endDate = wednesday))
            meetingId = store.save(CalendarEvent(title = "Friday", date = friday, endDate = friday))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("open-drawer").performClick()
        ui.onNodeWithTag("choose-Week").performClick()
        ui.onNodeWithTag("view-Week").assertExists()
        val trip = ui.onNodeWithTag("event-$tripId", useUnmergedTree = true)
        val tripRect = trip.fetchSemanticsNode().boundsInRoot
        val mondayRect = ui.onNodeWithTag("day-header-$monday", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val wednesdayRect = ui.onNodeWithTag("day-header-$wednesday", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val thursdayRect = ui.onNodeWithTag("day-header-$thursday", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val fridayRect = ui.onNodeWithTag("day-header-$friday", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val fridayEvent = ui.onNodeWithTag("event-$meetingId", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("Trip starts in Monday's column", tripRect.left >= mondayRect.left)
        assertTrue("Trip covers Wednesday", tripRect.right >= wednesdayRect.center.x)
        assertTrue("Trip ends before Thursday", tripRect.right <= thursdayRect.left)
        assertTrue("Friday's event is not drawn beneath Monday", fridayEvent.left >= fridayRect.left)
        assertTrue("Friday's event ends in its own column", fridayEvent.right <= fridayRect.right)
        trip.performTouchInput { click(Offset(wednesdayRect.center.x - tripRect.left, tripRect.height / 2)) }
        ui.onNodeWithTag("details-title").assertTextEquals("Trip")
    }

    @Test fun crowdedWeekAllDayHeaderScrollsToEveryEventWithoutHidingTheHourGrid() {
        val date = LocalDate.of(2027, 2, 6)
        val zone = ZoneId.of("UTC")
        val environment = CalendarEnvironment(Clock.fixed(date.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        var lastId = 0L
        ui.activityRule.scenario.onActivity { activity ->
            val store = LocalEvents(activity, "week-crowded-${System.nanoTime()}.db")
            for (index in 1..18) lastId = store.save(CalendarEvent(title = "E%02d".format(index), date = date))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("open-drawer").performClick()
        ui.onNodeWithTag("choose-Week").performClick()
        val header = ui.onNodeWithTag("day-events").fetchSemanticsNode().boundsInRoot
        val grid = ui.onNodeWithTag("time-viewport").fetchSemanticsNode().boundsInRoot
        val density = ui.activity.resources.displayMetrics.density
        assertTrue("All-day header must be capped: $header", header.height <= 260f * density + 1f)
        assertTrue("Hour grid remains visible: $grid", grid.height >= 120f * density)
        assertTrue("Hour grid stays beneath the all-day header", grid.top >= header.bottom)
        ui.onNodeWithTag("event-$lastId", useUnmergedTree = true).performScrollTo().performClick()
        ui.onNodeWithTag("details-title").assertTextEquals("E18")
    }

    @Test fun detailsShowDateThenTimeThenRecurrenceInOneAlignedSection() {
        val date = LocalDate.of(2027, 2, 6)
        val zone = ZoneId.of("UTC")
        val environment = CalendarEnvironment(Clock.fixed(date.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        var id = 0L
        ui.activityRule.scenario.onActivity { activity ->
            val store = LocalEvents(activity, "details-lines-${System.nanoTime()}.db")
            id = store.save(CalendarEvent(title = "Course", description = "Bring notes", date = date,
                time = LocalTime.of(9, 0), originZone = "UTC",
                recurrence = RecurrenceRule(RecurrenceUnit.Days, interval = 1, count = 3)))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("date-$date").performClick()
        ui.onNodeWithTag("event-$id", useUnmergedTree = true).performScrollTo().performClick()
        val title = ui.onNodeWithTag("details-title").fetchSemanticsNode().boundsInRoot
        val writtenDate = ui.onNodeWithTag("details-date").assertTextEquals("Saturday 6 February 2027")
            .fetchSemanticsNode().boundsInRoot
        val time = ui.onNodeWithTag("details-time").assertTextEquals("09:00 – 10:00")
            .fetchSemanticsNode().boundsInRoot
        val recurrence = ui.onNodeWithTag("details-recurrence").assertTextEquals("Every day; After 3 occurrences")
            .fetchSemanticsNode().boundsInRoot
        val description = ui.onNodeWithTag("details-description").assertTextEquals("Bring notes")
            .fetchSemanticsNode().boundsInRoot
        assertTrue("Title, date, time, recurrence, description must read in that order",
            title.bottom <= writtenDate.top && writtenDate.bottom <= time.top &&
                time.bottom <= recurrence.top && recurrence.bottom <= description.top)
        val tolerance = 1f * ui.activity.resources.displayMetrics.density
        assertTrue("The three event-info lines share one aligned column",
            kotlin.math.abs(writtenDate.left - time.left) < tolerance &&
                kotlin.math.abs(time.left - recurrence.left) < tolerance)
        val sheet = ui.onNodeWithTag("event-details")
        val sheetBounds = sheet.fetchSemanticsNode().boundsInRoot
        val image = sheet.captureToImage().toPixelMap()
        val first = (title.bottom - sheetBounds.top).toInt() + 2
        val last = (writtenDate.top - sheetBounds.top).toInt() - 2
        assertTrue("There is space between the title and date", first < last)
        val background = image[image.width / 2, first].toArgb()
        for (y in first..last) assertEquals("No rule between title and date at y=$y",
            background, image[image.width / 2, y].toArgb())
        val stripX = (22f * tolerance).toInt()
        val stripColor = image[stripX, (title.center.y - sheetBounds.top).toInt()].toArgb()
        assertTrue("The brand strip must not be the sheet background", stripColor != background)
        for (y in (title.top - sheetBounds.top).toInt() + 2 until
            (recurrence.bottom - sheetBounds.top).toInt() - tolerance.toInt()) {
            assertEquals("The brand strip must continue through title, date, time and recurrence at y=$y",
                stripColor, image[stripX, y].toArgb())
        }
    }

    @Test fun detailsActionsAreAccessibleIconsAboveTheEventInformation() {
        val date = LocalDate.of(2027, 2, 6)
        val zone = ZoneId.of("UTC")
        val environment = CalendarEnvironment(Clock.fixed(date.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        var id = 0L
        ui.activityRule.scenario.onActivity { activity ->
            val store = LocalEvents(activity, "details-icons-${System.nanoTime()}.db")
            id = store.save(CalendarEvent(title = "Trip", date = date))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("date-$date").performClick()
        ui.onNodeWithTag("event-$id", useUnmergedTree = true).performClick()
        val title = ui.onNodeWithTag("details-title").fetchSemanticsNode().boundsInRoot
        val density = ui.activity.resources.displayMetrics.density
        listOf("details-back" to "Back", "details-edit" to "Edit", "details-delete" to "Delete").forEach { (tag, label) ->
            val action = ui.onNodeWithTag(tag).assertHasClickAction().assertContentDescriptionEquals(label)
                .fetchSemanticsNode().boundsInRoot
            assertTrue("$label must be an icon above the title", action.bottom <= title.top)
            assertTrue("$label needs a 48dp touch target", action.width >= 48f * density - 1f && action.height >= 48f * density - 1f)
            ui.onAllNodesWithText(label, useUnmergedTree = true).assertCountEquals(0)
        }
        val sheet = ui.onNodeWithTag("event-details")
        val sheetBounds = sheet.fetchSemanticsNode().boundsInRoot
        val back = ui.onNodeWithTag("details-back").fetchSemanticsNode().boundsInRoot
        val pixels = sheet.captureToImage().toPixelMap()
        val first = (back.bottom - sheetBounds.top).toInt() + 1
        val last = (title.top - sheetBounds.top).toInt() - 2
        assertTrue("There is space between the icon bar and title", first < last)
        val background = pixels[pixels.width / 2, first].toArgb()
        for (y in first..last) assertEquals("No divider beneath top icons at y=$y",
            background, pixels[pixels.width / 2, y].toArgb())
        ui.onNodeWithTag("details-delete").performClick()
        ui.onNodeWithTag("details-delete-question").assertExists()
        ui.onNodeWithTag("details-delete-cancel").performClick()
        ui.onNodeWithTag("details-back").performClick()
        ui.onNodeWithTag("event-details").assertDoesNotExist()
    }

    @Test fun movingTheStartOfAOneHourSavedEventMovesItsEndAndKeepsItsIdentity() {
        val date = LocalDate.of(2027, 2, 6)
        val zone = ZoneId.of("UTC")
        val environment = CalendarEnvironment(Clock.fixed(date.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        lateinit var store: LocalEvents
        var id = 0L
        ui.activityRule.scenario.onActivity { activity ->
            store = LocalEvents(activity, "single-edit-${System.nanoTime()}.db")
            id = store.save(CalendarEvent(title = "Dentist", description = "Checkup", date = date,
                time = LocalTime.of(9, 30), originZone = "UTC"))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("date-$date").performClick()
        ui.onNodeWithTag("event-$id", useUnmergedTree = true).performScrollTo().performClick()
        ui.onNodeWithTag("details-edit").performClick()
        ui.onNodeWithTag("event-title", useUnmergedTree = true).performTextReplacement("Consultation")
        ui.onNodeWithTag("event-description", useUnmergedTree = true).performTextReplacement("Followup")
        ui.onNodeWithTag("event-date", useUnmergedTree = true).performTextReplacement("2027-02-07")
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).performTextReplacement("11:00")
        ui.onNodeWithTag("event-end-date", useUnmergedTree = true).assertTextEquals("Sunday, 7 February")
        ui.onNodeWithTag("event-end-hour", useUnmergedTree = true).assertTextEquals("12:00")
        ui.onNodeWithTag("event-save").performScrollTo().performClick()
        ui.onNodeWithTag("event-error").assertDoesNotExist()
        ui.onNodeWithTag("event-editor").assertDoesNotExist()
        val saved = store.all().single()
        assertEquals(id, saved.id)
        assertEquals(LocalDate.of(2027, 2, 7), saved.date)
        assertEquals(LocalTime.NOON, saved.endTime)
        ui.onNodeWithTag("event-$id", useUnmergedTree = true).performScrollTo().performClick()
        ui.onNodeWithTag("details-title").assertTextEquals("Consultation")
        ui.onNodeWithTag("details-time").assertTextEquals("11:00 – 12:00")
        ui.onNodeWithTag("details-description").assertTextEquals("Followup")
    }

    @Test fun convertingASavedAllDayEventToTimedProposesOneHourAndKeepsItsId() {
        val date = LocalDate.of(2027, 2, 6)
        val zone = ZoneId.of("UTC")
        val environment = CalendarEnvironment(Clock.fixed(date.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        lateinit var store: LocalEvents
        var id = 0L
        ui.activityRule.scenario.onActivity { activity ->
            store = LocalEvents(activity, "single-mode-${System.nanoTime()}.db")
            id = store.save(CalendarEvent(title = "Switch", date = date))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("date-$date").performClick()
        ui.onNodeWithTag("event-$id", useUnmergedTree = true).performClick()
        ui.onNodeWithTag("details-edit").performClick()
        ui.onNodeWithTag("event-all-day-switch").performClick()
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).performTextReplacement("09:00")
        ui.onNodeWithTag("event-end-date", useUnmergedTree = true).assertTextEquals("Saturday, 6 February")
        ui.onNodeWithTag("event-end-hour", useUnmergedTree = true).assertTextEquals("10:00")
        ui.onNodeWithTag("event-save").performScrollTo().performClick()
        ui.onNodeWithTag("event-editor").assertDoesNotExist()
        val saved = store.all().single()
        assertEquals(id, saved.id)
        assertEquals(LocalTime.of(9, 0), saved.time)
        assertEquals(LocalTime.of(10, 0), saved.endTime)
    }

    @Test fun editingOneRecurringPositionMovesOnlyThatNominalOccurrence() {
        val first = LocalDate.of(2027, 6, 1)
        val nominal = first.plusDays(2)
        val zone = ZoneId.of("UTC")
        val environment = CalendarEnvironment(Clock.fixed(first.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        lateinit var store: LocalEvents
        var id = 0L
        ui.activityRule.scenario.onActivity { activity ->
            store = LocalEvents(activity, "single-occurrence-${System.nanoTime()}.db")
            id = store.save(CalendarEvent(title = "Course", description = "Base", date = first,
                time = LocalTime.of(9, 0), recurrence = RecurrenceRule(RecurrenceUnit.Days, 1)))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("date-$nominal").performClick()
        ui.onNodeWithTag("event-$id", useUnmergedTree = true).performScrollTo().performClick()
        ui.onNodeWithTag("details-edit").performClick()
        ui.onNodeWithTag("details-edit-occurrence").performClick()
        ui.onNodeWithTag("event-title", useUnmergedTree = true).performTextReplacement("Custom")
        ui.onNodeWithTag("event-description", useUnmergedTree = true).performTextReplacement("Local")
        ui.onNodeWithTag("event-date", useUnmergedTree = true).performTextReplacement("2027-06-04")
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).performTextReplacement("11:00")
        ui.onNodeWithTag("event-save").performScrollTo().performClick()
        ui.onNodeWithTag("event-editor").assertDoesNotExist()
        val series = store.all().single()
        assertEquals(id, series.id)
        assertEquals(first, series.date)
        assertEquals(listOf(1, 2, 4, 4, 5, 6, 7),
            series.occurrencesIn(first, first.plusDays(6)).map { it.date.dayOfMonth })
        assertEquals(nominal, series.occurrencesIn(first, first.plusDays(6))
            .single { it.title == "Custom" }.nominalDate)
    }

    @Test fun futureScopedDailyToWeeklyEditKeepsEarlierDaysAndContinues() {
        val first = LocalDate.of(2027, 6, 1)
        val boundary = first.plusDays(2)
        val zone = ZoneId.of("UTC")
        val environment = CalendarEnvironment(Clock.fixed(first.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        lateinit var store: LocalEvents
        var id = 0L
        ui.activityRule.scenario.onActivity { activity ->
            store = LocalEvents(activity, "future-scope-${System.nanoTime()}.db")
            id = store.save(CalendarEvent(title = "Course", date = first, time = LocalTime.of(9, 0),
                recurrence = RecurrenceRule(RecurrenceUnit.Days, 1)))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("date-$boundary").performClick()
        ui.onNodeWithTag("event-$id", useUnmergedTree = true).performScrollTo().performClick()
        ui.onNodeWithTag("details-edit").performClick()
        ui.onNodeWithTag("details-edit-future").performClick()
        ui.onNodeWithTag("event-repeat-unit-adjuster", useUnmergedTree = true)
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(1f) }
        ui.onNodeWithTag("event-repeat-unit", useUnmergedTree = true).assertTextEquals("Week")
        ui.onNodeWithTag("event-save").performScrollTo().performClick()
        ui.onNodeWithTag("event-editor").assertDoesNotExist()
        val series = store.all().single()
        assertEquals(id, series.id)
        assertEquals(first, series.date)
        assertEquals(listOf(1, 2, 3, 10, 17, 24),
            series.occurrencesIn(first, first.plusDays(23)).map { it.date.dayOfMonth })
    }

    @Test fun cancellingAStructuralResetWarningLeavesRecurringExceptionsUntouched() {
        val first = LocalDate.of(2027, 6, 1)
        val boundary = first.plusDays(2)
        val environment = CalendarEnvironment(Clock.fixed(first.atTime(12, 0).atZone(ZoneId.of("UTC")).toInstant(), ZoneId.of("UTC")), Locale.US, true)
        lateinit var store: LocalEvents
        var id = 0L
        ui.activityRule.scenario.onActivity { activity ->
            store = LocalEvents(activity, "warning-cancel-${System.nanoTime()}.db")
            id = store.save(CalendarEvent(title = "Course", date = first, time = LocalTime.of(9, 0),
                recurrence = RecurrenceRule(RecurrenceUnit.Days, 1)))
            val second = store.all().single().occurrencesIn(first.plusDays(1), first.plusDays(1)).single()
            check(store.editOccurrence(id, first.plusDays(1), second.copy(title = "Custom")))
            check(store.cancelOccurrence(id, first.plusDays(3)))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("date-$boundary").performClick()
        ui.onNodeWithTag("event-$id", useUnmergedTree = true).performScrollTo().performClick()
        ui.onNodeWithTag("details-edit").performClick()
        ui.onNodeWithTag("details-edit-series").performClick()
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).performTextReplacement("10:00")
        ui.onNodeWithTag("event-save").performScrollTo().performClick()
        ui.onNodeWithTag("event-reset-warning").assertExists()
        ui.onNodeWithTag("event-reset-message").assertTextContains("deleted occurrences may return", substring = true)
        assertEquals(setOf(first.plusDays(3)), store.all().single().cancelledDates)
        ui.onNodeWithTag("event-reset-cancel").performClick()
        ui.onNodeWithTag("event-reset-warning").assertDoesNotExist()
        ui.onNodeWithTag("event-close").performClick()
        assertEquals("Custom", store.all().single().occurrencesIn(first.plusDays(1), first.plusDays(1)).single().title)
        assertEquals(setOf(first.plusDays(3)), store.all().single().cancelledDates)
        assertEquals(LocalTime.of(9, 0), store.all().single().time)
    }

    @Test fun changingDisplayZoneMovesTimedDayButKeepsAllDayAndTheEditingOrigin() {
        val origin = ZoneId.of("Europe/Paris")
        val january15 = LocalDate.of(2027, 1, 15)
        val environment = mutableStateOf(CalendarEnvironment(
            Clock.fixed(january15.atTime(12, 0).atZone(origin).toInstant(), origin), Locale.US, true))
        var id = 0L
        ui.activityRule.scenario.onActivity { activity ->
            val store = LocalEvents(activity, "zone-display-${System.nanoTime()}.db")
            id = store.save(CalendarEvent(title = "Dentist", date = january15, time = LocalTime.of(9, 0),
                originZone = "Europe/Paris", elapsedMinutes = 60))
            store.save(CalendarEvent(title = "Picnic", date = january15))
            activity.setContent { CalendarApp(environment.value, store) }
        }
        environment.value = environment.value.copy(clock = environment.value.clock.withZone(ZoneId.of("Pacific/Honolulu")))
        val january14 = january15.minusDays(1)
        ui.onNodeWithTag("date-$january14").performClick()
        ui.onNodeWithTag("event-$id", useUnmergedTree = true).performScrollTo()
        ui.onNodeWithText("22:00  Dentist", substring = true, useUnmergedTree = true).assertExists().performClick()
        ui.onNodeWithTag("details-edit").performClick()
        ui.onNodeWithTag("event-date", useUnmergedTree = true).assertTextEquals("Friday, 15 January")
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).assertTextEquals("09:00")
        ui.onNodeWithTag("event-zone").assertTextEquals("Time zone: Europe/Paris")
        ui.onNodeWithTag("event-close").performClick()
        ui.onNodeWithTag("open-drawer").performClick()
        ui.onNodeWithTag("choose-Month").performClick()
        ui.onNodeWithTag("date-$january15").performClick()
        ui.onNodeWithText("All day  Picnic", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test fun anOpenDetailsSheetUpdatesWhenThePhoneZoneChanges() {
        val paris = ZoneId.of("Europe/Paris")
        val date = LocalDate.of(2027, 1, 15)
        val environment = mutableStateOf(CalendarEnvironment(
            Clock.fixed(date.atTime(12, 0).atZone(paris).toInstant(), paris), Locale.US, true))
        var id = 0L
        ui.activityRule.scenario.onActivity { activity ->
            val store = LocalEvents(activity, "zone-details-${System.nanoTime()}.db")
            id = store.save(requireNotNull(app.local.calendar.validateEvent("Dentist", date.toString(), false,
                "09:00", zone = "Europe/Paris")))
            activity.setContent { CalendarApp(environment.value, store) }
        }
        ui.onNodeWithTag("date-$date").performClick()
        ui.onNodeWithTag("event-$id", useUnmergedTree = true).performScrollTo().performClick()
        ui.onNodeWithTag("details-time").assertTextEquals("09:00 – 10:00")
        environment.value = environment.value.copy(clock = environment.value.clock.withZone(ZoneId.of("Pacific/Honolulu")))
        ui.onNodeWithTag("details-date").assertTextEquals("Thursday 14 January 2027")
        ui.onNodeWithTag("details-time").assertTextEquals("22:00 – 23:00")
        ui.onNodeWithTag("details-edit").performClick()
        ui.onNodeWithTag("event-date", useUnmergedTree = true).assertTextEquals("Friday, 15 January")
        ui.onNodeWithTag("event-hour", useUnmergedTree = true).assertTextEquals("09:00")
    }

    @Test fun simultaneousTimedEventsOccupySeparateColoredHourBlocks() {
        val date = LocalDate.of(2027, 2, 6)
        val zone = ZoneId.of("UTC")
        val environment = CalendarEnvironment(Clock.fixed(date.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        var alpha = 0L
        var beta = 0L
        ui.activityRule.scenario.onActivity { activity ->
            val store = LocalEvents(activity, "hour-block-${System.nanoTime()}.db")
            alpha = store.save(CalendarEvent(title = "Alpha", date = date, time = LocalTime.of(9, 30), originZone = "UTC"))
            beta = store.save(CalendarEvent(title = "Beta", date = date, time = LocalTime.of(9, 30), originZone = "UTC"))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("date-$date").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.onNodeWithTag("view-Day").assertExists()
        val left = ui.onNodeWithTag("event-$alpha", useUnmergedTree = true).performScrollTo()
        val first = left.fetchSemanticsNode().boundsInRoot
        val second = ui.onNodeWithTag("event-$beta", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val density = ui.activity.resources.displayMetrics.density
        assertTrue("09:30 appointments share their vertical position", kotlin.math.abs(first.top - second.top) < 2f * density)
        assertTrue("Independent overlap lanes do not cover each other", first.right <= second.left + 2f * density)
        assertTrue(first.height >= 50f * density)
        val image = left.captureToImage().toPixelMap()
        assertEquals(SuiteColors.Accent.toArgb(), image[image.width - 4, image.height / 2].toArgb())
        ui.onNodeWithTag("event-$beta", useUnmergedTree = true).performClick()
        ui.onNodeWithTag("details-title").assertTextEquals("Beta")
    }

    @Test fun dateNumberNavigatesAcrossMonthAfterRecurringEventIsDisplayed() {
        val zone = ZoneId.of("UTC")
        val first = LocalDate.of(2027, 12, 27)
        val environment = CalendarEnvironment(Clock.fixed(first.atTime(12, 0).atZone(zone).toInstant(), zone), Locale.US, true)
        ui.activityRule.scenario.onActivity { activity ->
            val store = LocalEvents(activity, "month-nav-${System.nanoTime()}.db")
            store.save(CalendarEvent(title = "Course", date = first, time = LocalTime.of(9, 0), originZone = "UTC",
                recurrence = RecurrenceRule(RecurrenceUnit.Weeks, interval = 2, count = 3)))
            activity.setContent { CalendarApp(environment, store) }
        }
        ui.onNodeWithTag("view-Month").assertExists()
        ui.onNodeWithTag("number-2027-12-27", useUnmergedTree = true).performTouchInput { click() }
        ui.onNodeWithTag("day-header-2027-12-27").assertExists()
        ui.onNodeWithTag("event-details").assertDoesNotExist()
        ui.onNodeWithTag("open-drawer").performClick()
        ui.onNodeWithTag("choose-Month").performClick()
        ui.onNodeWithTag("month-grid").performTouchInput { swipeLeft() }
        ui.onNodeWithTag("number-2028-01-10", useUnmergedTree = true).performTouchInput { click() }
        ui.onNodeWithTag("day-header-2028-01-10").assertExists()
        ui.onNodeWithTag("event-details").assertDoesNotExist()
    }
}
