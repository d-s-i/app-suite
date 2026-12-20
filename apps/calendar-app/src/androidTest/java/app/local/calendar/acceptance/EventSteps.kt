package app.local.calendar.acceptance

import androidx.activity.compose.setContent
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import app.local.calendar.CalendarApp
import app.local.calendar.CalendarEnvironment
import app.local.calendar.LocalEvents
import app.local.calendar.MainActivity
import app.suite.design.SuiteColors
import app.local.calendar.monthTitle
import app.local.calendar.eventDateLabel
import app.local.calendar.eventEditorDateLabel
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Rule

/** Event-specific step handlers on the same parse-gherkin -> generated JUnit -> Compose runner. */
open class EventSteps {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private lateinit var store: LocalEvents
    private lateinit var environment: CalendarEnvironment
    private lateinit var injectedEnvironment: MutableState<CalendarEnvironment>
    private var matchingFragments = false
    private var fragmentEvidence = ""
    private var displayView = "Month"
    private var displayDate = LocalDate.of(2027, 2, 6)
    private var courseStart = LocalDate.of(2027, 1, 1)
    private var courseStepDays = 1L
    private var courseStarts = emptyList<LocalDate>()
    private var monthlyInterval = 1
    private var monthlyFirst: LocalDate? = null
    private var zoneDisplayDate = ""
    private var zoneDisplayHour = ""
    private var zoneNightHour = ""
    private var zoneView = "Month"
    private val zoneDurations = mutableListOf<Long>()
    private val zoneEditingEvidence = mutableListOf<Pair<String, String>>()
    private val actions = mutableListOf<Pair<Regex, (MatchResult) -> Unit>>()
    private fun step(pattern: String, action: (MatchResult) -> Unit) { actions += Regex(pattern) to action }
    private fun node(tag: String) = ui.onNodeWithTag(tag, useUnmergedTree = true)
    private fun present(tag: String) = ui.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    private fun open() {
        ui.activityRule.scenario.onActivity { activity ->
            store = LocalEvents(activity, "event-acceptance-${System.nanoTime()}.db")
            injectedEnvironment = mutableStateOf(environment)
            activity.setContent { CalendarApp(injectedEnvironment.value, store) }
        }
        ui.waitForIdle()
    }
    private fun month(target: YearMonth) {
        if (!present("view-Month")) choose("Month")
        val dates = ui.onAllNodes(SemanticsMatcher("calendar date") { it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }.startsWith("date-") }, useUnmergedTree = true).fetchSemanticsNodes()
        val first = dates.first().config[androidx.compose.ui.semantics.SemanticsProperties.TestTag].removePrefix("date-")
        val current = YearMonth.from(LocalDate.parse(first).plusDays(14))
        val delta = ChronoUnit.MONTHS.between(current, target).toInt()
        repeat(abs(delta)) { node("month-grid").performTouchInput { if (delta > 0) swipeLeft() else swipeRight() } }
    }
    private fun choose(view: String) {
        node("open-drawer").performClick()
        check(present("choose-$view")) { "Drawer failed to open: ${ui.onRoot(useUnmergedTree = true).printToString()}" }
        node("choose-$view").performClick()
    }
    private fun display(view: String, date: LocalDate) {
        month(YearMonth.from(date))
        check(!present("event-details")) { "Details unexpectedly open before navigating to $view $date" }
        if (view != "Month") {
            node("date-$date").performSemanticsAction(SemanticsActions.OnClick)
            check(present("view-Day") && !present("event-details")) { "Date-cell action did not open Day: ${ui.onRoot(useUnmergedTree = true).printToString()}" }
            if (view == "Week") choose(view)
        }
    }
    private fun changeDisplayZone(zone: String) {
        environment = environment.copy(clock = environment.clock.withZone(ZoneId.of(zone)))
        injectedEnvironment.value = environment
        ui.waitForIdle()
    }
    private fun fill(tag: String, text: String) { node(tag).performScrollTo().performTextReplacement(text) }
    private fun press(tag: String) {
        if (tag.startsWith("details-") || tag == "reminder-done") node(tag).performClick()
        else node(tag).performScrollTo().performClick()
    }
    private fun openEvent(text: String) {
        val representation = ui.onAllNodesWithText(text, substring = true, useUnmergedTree = true)[0]
        if (present("view-Month")) {
            val parent = requireNotNull(representation.fetchSemanticsNode().parent)
            val tag = parent.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag]
            ui.onAllNodesWithTag(tag, useUnmergedTree = true)[0].performSemanticsAction(SemanticsActions.OnClick)
        } else representation.performScrollTo().performClick()
        node("event-details").assertExists()
    }
    private fun chooseRepeat(unit: String, interval: Int) {
        ui.waitUntil(3_000) { present("event-repeat-unit-adjuster") }
        if (unit == "weeks") {
            node("event-repeat-unit-adjuster").performScrollTo().performTouchInput { swipeUp() }
            node("event-repeat-unit").assertTextEquals("Week")
        }
        if (interval != 1) {
            node("event-repeat-interval-adjuster").performSemanticsAction(SemanticsActions.SetProgress) { it((interval - 1).toFloat()) }
            node("event-repeat-interval").assertTextEquals(interval.toString())
        }
    }
    private fun draft(title: String, date: String, description: String, time: String?) {
        fill("event-title", title); fill("event-date", date); fill("event-description", description)
        if (time == null) press("event-all-day-switch") else fill("event-hour", time)
    }
    private fun createFixture(title: String, date: String, description: String, time: String?) {
        node("create-event").performClick(); draft(title, date, description, time); press("event-save")
        node("event-editor").assertDoesNotExist()
    }
    private fun createCourse(date: String, interval: String, unit: String, endHour: String = "10:00", description: String = "") {
        courseStart = LocalDate.parse(date)
        courseStepDays = interval.toLong() * if (unit == "weeks") 7L else 1L
        node("create-event").performClick()
        fill("event-title", "Course"); fill("event-date", date); fill("event-hour", "09:00")
        if (description.isNotEmpty()) fill("event-description", description)
        if (endHour != "10:00") fill("event-end-hour", endHour)
        press("event-repeat-row")
        chooseRepeat(unit, interval.toInt())
        node("event-repeat-ending-date").assertDoesNotExist()
        node("event-repeat-ending-count").assertDoesNotExist()
        press("event-save")
        node("event-editor").assertDoesNotExist()
    }
    private fun monthlySelector(tag: String, index: Int) {
        node("$tag-adjuster").performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(index.toFloat()) }
    }
    private fun configureMonthly(interval: Int, day: Int? = null, ordinal: String? = null, weekday: String? = null) {
        monthlyInterval = interval
        press("event-repeat-row")
        ui.waitUntil(3_000) { present("event-repeat-unit-adjuster") }
        monthlySelector("event-repeat-unit", 2)
        if (interval != 1) fill("event-repeat-month-interval", interval.toString())
        if (day != null) monthlySelector("event-month-day", day - 1) else {
            monthlySelector("event-month-pattern", 1)
            monthlySelector("event-month-ordinal", listOf("first", "second", "third", "fourth", "fifth", "last").indexOf(ordinal))
            monthlySelector("event-month-weekday", java.time.DayOfWeek.valueOf(requireNotNull(weekday).uppercase(Locale.ROOT)).value - 1)
        }
        listOf("event-repeat-ending-date", "event-repeat-ending-count", "event-repeat-until", "event-repeat-count").forEach {
            node(it).assertDoesNotExist()
        }
    }
    private fun monthlyDraft(lower: LocalDate, interval: Int, day: Int? = null, ordinal: String? = null,
        weekday: String? = null, span: Int = 1) {
        month(YearMonth.from(lower))
        node("create-event").performClick()
        fill("event-title", "Course")
        press("event-all-day-switch")
        fill("event-date", lower.toString())
        if (span > 1) fill("event-end-date", lower.plusDays((span - 1).toLong()).toString())
        configureMonthly(interval, day, ordinal, weekday)
    }
    private fun saveMonthly() {
        press("event-save")
        node("event-editor").assertDoesNotExist()
    }
    private fun assertMonthlyWindow(first: LocalDate, last: LocalDate, occupied: Set<LocalDate>) {
        var day = first
        while (day <= last) {
            month(YearMonth.from(day))
            val end = minOf(last, YearMonth.from(day).atEndOfMonth())
            while (day <= end) {
                assertEquals("Course on $day", if (day in occupied) 1 else 0,
                    monthTitles(day.toString()).count { it == "Course" })
                day = day.plusDays(1)
            }
        }
    }
    private fun readableDate(date: String): String = LocalDate.parse(date)
        .format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.US))
    private fun assertDetailsDates(start: String, end: String) {
        node("details-date").assertTextEquals(if (start == end) readableDate(start)
            else "${readableDate(start)} – ${readableDate(end)}")
    }
    private fun assertAllDayDetails(start: String, end: String) {
        assertDetailsDates(start, end)
        node("details-time").assertTextEquals("All day")
    }
    private fun assertTimedDetails(start: String, startHour: String, end: String, endHour: String) {
        assertDetailsDates(start, end)
        node("details-time").assertTextEquals("$startHour – $endHour")
    }
    private fun assertMonthlyDetails(start: LocalDate, end: LocalDate, rule: String) {
        display("Day", start)
        ui.onNodeWithText("Course", substring = true, useUnmergedTree = true).performScrollTo().performClick()
        node("details-title").assertTextEquals("Course")
        assertAllDayDetails(start.toString(), end.toString())
        node("details-recurrence").assertTextEquals(rule)
        node("details-back").performClick()
    }
    private fun deleteScope(scope: String) {
        node("details-delete").performClick()
        node("details-delete-question").assertExists()
        node(if (scope == "this occurrence") "details-delete-occurrence" else "details-delete-series").performClick()
    }
    private fun courseAt(date: LocalDate, expected: Boolean, hour: String = "09:00") {
        display("Day", date)
        val rows = ui.onAllNodesWithText("$hour  Course", substring = true, useUnmergedTree = true)
        assertEquals("Course at $date", if (expected) 1 else 0, rows.fetchSemanticsNodes().size)
    }
    private fun courseDetails(date: LocalDate, endHour: String) {
        courseAt(date, true)
        ui.onNodeWithText("09:00  Course", substring = true, useUnmergedTree = true).performScrollTo().performClick()
        node("details-title").assertTextEquals("Course")
        assertTimedDetails(date.toString(), "09:00", date.toString(), endHour)
        node("details-back").performClick()
    }
    private fun detailsDurationMinutes(): Long {
        val dateText = node("details-date").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("")
        val timeText = node("details-time").fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("")
        val dates = Regex("[A-Za-z]+ \\d{1,2} [A-Za-z]+ \\d{4}").findAll(dateText).map {
            LocalDate.parse(it.value, java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.US))
        }.toList()
        val hours = Regex("\\b\\d{2}:\\d{2}\\b").findAll(timeText).map { java.time.LocalTime.parse(it.value) }.toList()
        assertTrue(dates.size in 1..2)
        assertEquals(2, hours.size)
        return java.time.Duration.between(dates.first().atTime(hours.first()).atZone(environment.clock.zone).toInstant(),
            dates.last().atTime(hours.last()).atZone(environment.clock.zone).toInstant()).toMinutes()
    }
    private fun assertCourseDurations(minutes: Long) {
        for (date in courseStarts) {
            courseAt(date, true)
            ui.onNodeWithText("09:00  Course", substring = true, useUnmergedTree = true).performScrollTo().performClick()
            assertEquals("Elapsed duration at $date", minutes, detailsDurationMinutes())
            node("details-back").performClick()
        }
    }
    private fun openTimedAt(date: String, title: String, hour: String = "09:00") {
        if (present("event-details")) press("details-back")
        display("Day", LocalDate.parse(date))
        val matches = ui.onAllNodesWithText("$hour  $title", substring = true, useUnmergedTree = true)
        assertEquals("$title at $hour on $date", 1, matches.fetchSemanticsNodes().size)
        matches[0].performScrollTo().performClick()
        node("details-title").assertTextEquals(title)
    }
    private fun editTimedAt(date: String, scope: String, title: String = "Course", hour: String = "09:00") {
        openTimedAt(date, title, hour)
        node("details-edit").performClick()
        node(when (scope) {
            "this occurrence" -> "details-edit-occurrence"
            "this and future" -> "details-edit-future"
            "whole series" -> "details-edit-series"
            else -> error("Unknown edit scope: $scope")
        }).performClick()
        node("event-editor").assertExists()
    }
    private fun prepareCourseExceptions() {
        createCourse("2027-06-01", "1", "days", description = "Base")
        editTimedAt("2027-06-02", "this occurrence")
        fill("event-title", "Custom"); fill("event-description", "Local"); press("event-save")
        node("event-editor").assertDoesNotExist()
        editTimedAt("2027-06-03", "this occurrence")
        fill("event-hour", "11:00"); press("event-save")
        node("event-editor").assertDoesNotExist()
        openTimedAt("2027-06-04", "Course")
        node("details-delete").performClick()
        node("details-delete-occurrence").performClick()
        node("details-delete-confirm").performClick()
        node("event-details").assertDoesNotExist()
    }
    private fun assertCourseFixtureUnchanged() {
        assertTimedAt("2027-06-01", "Course", "Base", "09:00")
        assertTimedAt("2027-06-02", "Custom", "Local", "09:00")
        assertTimedAt("2027-06-03", "Course", "Base", "11:00")
        courseAt(LocalDate.parse("2027-06-04"), false)
        for (day in 5..7) assertTimedAt("2027-06-%02d".format(Locale.US, day), "Course", "Base", "09:00")
    }
    private fun ensureTimedDetails(date: String, hour: String) {
        if (present("event-details")) return
        display("Day", LocalDate.parse(date))
        val title = listOf("Night", "Course", "Dentist").singleOrNull { name ->
            ui.onAllNodesWithText("$hour  $name", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        } ?: error("No unique timed event at $date $hour")
        openTimedAt(date, title, hour)
    }
    private fun assertDisplayedTimed(date: String, title: String, hour: String) {
        if (present("event-details")) press("details-back")
        display("Day", LocalDate.parse(date))
        assertEquals("$title at $hour on $date", 1,
            ui.onAllNodesWithText("$hour  $title", substring = true, useUnmergedTree = true).fetchSemanticsNodes().size)
    }
    private fun assertTimedAt(date: String, title: String, description: String, hour: String) {
        openTimedAt(date, title, hour)
        node("details-description").assertTextEquals(description)
        node("details-time").assertTextEquals("$hour – ${java.time.LocalTime.parse(hour).plusHours(1)}")
        press("details-back")
    }
    private fun label(title: String): Boolean = ui.onAllNodesWithText(title, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    // One semantics snapshot avoids mixing bars and +N from different frames while the Month grid recomposes.
    private fun monthSnapshot(day: String): Pair<List<String>, Int> {
        val nodes = mutableListOf<androidx.compose.ui.semantics.SemanticsNode>()
        fun visit(current: androidx.compose.ui.semantics.SemanticsNode) {
            nodes += current
            current.children.forEach(::visit)
        }
        visit(ui.onRoot(useUnmergedTree = true).fetchSemanticsNode())
        val tags = androidx.compose.ui.semantics.SemanticsProperties.TestTag
        val cell = nodes.single { it.config.getOrElse(tags) { "" } == "date-$day" }.boundsInRoot
        val titles = nodes.filter { it.config.getOrElse(tags) { "" }.startsWith("month-bar-") }
            .filter { bar -> cell.center.x in bar.boundsInRoot.left..bar.boundsInRoot.right &&
                bar.boundsInRoot.center.y in cell.top..cell.bottom }
            .map { it.config[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription].joinToString("") }
        val overflow = nodes.singleOrNull { it.config.getOrElse(tags) { "" } == "overflow-$day" }
        val overflowText = overflow?.config?.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }
            ?.joinToString("")
        val hidden = overflowText?.removePrefix("+")?.toIntOrNull() ?: 0
        if (hidden > 0) {
            assertEquals("+$hidden", overflowText)
            assertTrue("Overflow must be clickable for $day", requireNotNull(overflow).config.contains(SemanticsActions.OnClick))
        }
        return titles to hidden
    }
    private fun monthTitles(day: String): List<String> = monthSnapshot(day).first
    fun runScenario(id: String, steps: List<Pair<String, String>>) {
        val reminders = id.startsWith("REMINDERS-001-")
        require(reminders || id.startsWith("EVENTS-001-"))
        val today = steps.firstOrNull { it.second.startsWith("the phone date is ") }?.second?.removePrefix("the phone date is ")
            ?: steps.firstNotNullOfOrNull { Regex("\\d{4}-\\d{2}-\\d{2}").find(it.second)?.value }
            ?: (if (reminders) "2028-02-15" else error("$id: no fixture date"))
        val zone = if (reminders) "UTC" else steps.first { it.second.startsWith("the phone time zone is ") }
            .second.removePrefix("the phone time zone is ")
        environment = CalendarEnvironment(Clock.fixed(LocalDate.parse(today).atTime(12, 0).atZone(ZoneId.of(zone)).toInstant(), ZoneId.of(zone)), Locale.US, true)
        open()
        if (reminders) registerReminders() else register()
        var phase = "Given"
        for ((keyword, text) in steps) {
            if (keyword != "And") phase = keyword
            val matches = actions.mapNotNull { (pattern, action) -> pattern.matchEntire("$phase $text")?.let { action to it } }
            check(matches.size == 1) { "$id: expected exactly one step handler for $phase $text; found ${matches.size}" }
            try { matches.single().let { (action, match) -> action(match) } }
            catch (error: Throwable) { throw AssertionError("$id: $phase $text", error) }
        }
    }
    private fun registerReminders() {
        val first = "2028-02-15"
        val second = "2028-02-16"
        fun options() { if (!present("reminder-choices")) press("event-reminders") }
        fun selected(labels: Set<String>) {
            if (!present("reminder-choices")) {
                node("event-reminders").assert(hasText("Add reminder") or hasAnyDescendant(hasText("Add reminder")))
                if (labels.isEmpty()) node("event-reminder-list").assertDoesNotExist()
                else {
                    val rows = hasAnyAncestor(hasTestTag("event-reminder-list")) and
                        SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text)
                    ui.onAllNodes(rows, useUnmergedTree = true).assertCountEquals(labels.size)
                    labels.forEach { ui.onNode(rows and hasText("$it before"), useUnmergedTree = true).assertExists() }
                }
            }
            options()
            for (delay in app.local.calendar.ReminderDelay.entries) {
                val choice = node("reminder-${delay.name}")
                if (delay.label in labels) choice.assertIsOn() else choice.assertIsOff()
            }
        }
        fun chooseLabels(labels: List<String>) {
            options()
            for (label in labels) press("reminder-${app.local.calendar.ReminderDelay.entries.single { it.label == label }.name}")
        }
        fun save() { press("reminder-done"); press("event-save"); node("event-editor").assertDoesNotExist() }
        fun editDentist() { openTimedAt(first, "Dentist"); press("details-edit") }
        step("Given the owner opens a new event") { node("create-event").performClick() }
        step("Then no reminder is selected") { selected(emptySet()) }
        step("Then the available delays are (.+)") {
            val expected = it.groupValues[1].replace(" and ", ", ").split(", ")
            options()
            assertEquals(expected.size, ui.onAllNodes(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.ToggleableState), useUnmergedTree = true)
                .filter(hasAnyAncestor(hasTestTag("reminder-choices"))).fetchSemanticsNodes().size)
            expected.forEach { label -> ui.onNodeWithText("$label before", useUnmergedTree = true).assertExists() }
        }
        step("When the owner selects (.+) and (.+) and saves the event") {
            chooseLabels(it.groupValues.drop(1)); press("reminder-done")
            fill("event-title", "Dentist"); fill("event-hour", "09:00"); press("event-save")
        }
        step("Then reopening the editor shows exactly (.+) and (.+) once each") {
            editDentist(); selected(it.groupValues.drop(1).toSet())
        }
        step("When the owner removes the (.+) reminder and saves the event") { chooseLabels(it.groupValues.drop(1)); save() }
        step("Then reopening the editor shows only the (.+) reminder") { editDentist(); selected(setOf(it.groupValues[1])) }
        step("Given (.+) is a daily series with a (.+) reminder and a title exception named (.+) on its second occurrence") {
            assertEquals("Course", it.groupValues[1]); createCourse(first, "1", "days")
            editTimedAt(second, "this occurrence"); fill("event-title", it.groupValues[3]); chooseLabels(listOf(it.groupValues[2])); save()
        }
        step("When the owner changes the reminder choices from (.+) to (.+) and (.+)") {
            editTimedAt(second, "this occurrence", it.groupValues[1]); chooseLabels(listOf("1 hour", it.groupValues[2], it.groupValues[3]))
            ui.onNodeWithText("Reminders for the entire series", useUnmergedTree = true).assertExists(); save()
        }
        step("Then the reminder change applies to the entire series, with no reminder change limited to an occurrence or future occurrences") {
            assertEquals(setOf(app.local.calendar.ReminderDelay.FourHours, app.local.calendar.ReminderDelay.OneWeek), store.all().single().reminders)
        }
        step("Then both (.+) and (.+) show exactly the (.+) and (.+) reminders") {
            for ((date, title) in listOf(first to it.groupValues[1], second to it.groupValues[2])) {
                editTimedAt(date, "this occurrence", title); selected(it.groupValues.drop(3).toSet())
                press("reminder-done"); press("event-cancel")
            }
        }
        step("Then their titles remain different") {
            openTimedAt(first, "Course"); press("details-back"); openTimedAt(second, "Custom")
        }
    }

    private fun register() {
        step("Given the calendar contains no events") { assertFalse(label("Picnic") || label("Dentist") || label("Draft")) }
        step("Given the phone time zone is (.+)") {
            if (environment.clock.zone.id != it.groupValues[1]) changeDisplayZone(it.groupValues[1])
            assertEquals(it.groupValues[1], environment.clock.zone.id)
        }
        step("Given the phone date is (.+)") { assertEquals(LocalDate.parse(it.groupValues[1]), LocalDate.now(environment.clock)) }
        step("Given the phone language is English United States") { assertEquals(Locale.US, environment.locale) }
        step("Given the phone uses 24-hour time") { assertTrue(environment.is24Hour) }
        step("Given the phone has no network connection and no Google Play services") {
            val descriptor = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("settings get global airplane_mode_on")
            val output = android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).bufferedReader().use { it.readText().trim() }
            assertEquals("1", output)
        }
        step("When the owner creates Course at 09:00 starting (\\d{4}-\\d{2}-\\d{2}) every (\\d+) (days|weeks) without an ending choice") {
            createCourse(it.groupValues[1], it.groupValues[2], it.groupValues[3])
        }
        step("When the owner creates Course starting (\\d{4}-\\d{2}-\\d{2}) at 09:00 ending at 11:00 every (\\d+) (days|weeks) without an ending choice") {
            createCourse(it.groupValues[1], it.groupValues[2], it.groupValues[3], endHour = "11:00")
        }
        step("Then Course starts at 09:00 on (\\d{4}-\\d{2}-\\d{2}), (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            courseStarts = it.groupValues.drop(1).map(LocalDate::parse)
            assertEquals(courseStart, courseStarts.first())
            assertEquals(courseStart.plusDays(courseStepDays), courseStarts[1])
            assertEquals(courseStart.plusDays(2 * courseStepDays), courseStarts[2])
            var date = courseStarts.first()
            while (date <= courseStarts.last()) {
                courseAt(date, date in courseStarts)
                date = date.plusDays(1)
            }
        }
        step("Then Course starts three times from (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            val start = LocalDate.parse(it.groupValues[1]); val end = LocalDate.parse(it.groupValues[2])
            assertEquals(courseStart, start)
            courseStarts = (0..2).map { position -> start.plusDays(position * courseStepDays) }
            assertEquals(end, courseStarts.last())
            var date = start
            while (date <= end) {
                courseAt(date, date in courseStarts)
                date = date.plusDays(1)
            }
        }
        step("Then Course starts at 09:00 on (\\d{4}-\\d{2}-\\d{2})") { courseAt(LocalDate.parse(it.groupValues[1]), true) }
        step("Then Course also starts at 09:00 on (\\d{4}-\\d{2}-\\d{2})") { courseAt(LocalDate.parse(it.groupValues[1]), true) }
        step("Then each timed occurrence lasts 60 elapsed minutes") { assertCourseDurations(60L) }
        step("When the owner navigates to (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            display("Day", LocalDate.parse(it.groupValues[1]))
            assertEquals(LocalDate.parse("2030-01-03"), LocalDate.parse(it.groupValues[2]))
        }
        step("Then Course starts at 09:00 on each of those 3 dates") {
            for (offset in 0..2) courseAt(LocalDate.of(2030, 1, 1).plusDays(offset.toLong()), true)
        }
        step("Then its recurrence details show Every day without an end choice") {
            openEvent("09:00  Course")
            node("details-recurrence").assertTextEquals("Every day")
            node("details-title").assertTextEquals("Course")
        }
        step("When the owner creates all-day Course from (\\d{4}-\\d{2}-\\d{2}) every (\\d+) months on day (\\d+) without an ending choice") {
            monthlyDraft(LocalDate.parse(it.groupValues[1]), it.groupValues[2].toInt(), day = it.groupValues[3].toInt())
            saveMonthly()
        }
        step("When the owner creates all-day Course from (\\d{4}-\\d{2}-\\d{2}) every (\\d+) months on the (first|second|third|fourth|fifth|last) (Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday) without an ending choice") {
            monthlyDraft(LocalDate.parse(it.groupValues[1]), it.groupValues[2].toInt(),
                ordinal = it.groupValues[3], weekday = it.groupValues[4])
            saveMonthly()
        }
        step("When the owner creates all-day Course from (\\d{4}-\\d{2}-\\d{2}) every (\\d+) months on the (first|second|third|fourth|fifth|last) (Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday) with a (\\d+)-date inclusive range and no ending choice") {
            monthlyDraft(LocalDate.parse(it.groupValues[1]), it.groupValues[2].toInt(),
                ordinal = it.groupValues[3], weekday = it.groupValues[4], span = it.groupValues[5].toInt())
            saveMonthly()
        }
        step("Then the calendar returns to the originating view on the first occurrence date (\\d{4}-\\d{2}-\\d{2})") {
            val first = LocalDate.parse(it.groupValues[1])
            node("view-Month").assertExists()
            node("month-title").assertTextEquals(monthTitle(YearMonth.from(first), LocalDate.now(environment.clock), environment.locale))
            assertEquals(1, monthTitles(first.toString()).count { title -> title == "Course" })
            monthlyFirst = first
        }
        step("Then Course is all-day on exactly (.+) in the inclusive window from (\\d{4}-\\d{2}-\\d{2}) to the third occurrence") {
            val starts = Regex("\\d{4}-\\d{2}-\\d{2}").findAll(it.groupValues[1]).map { match -> LocalDate.parse(match.value) }.toList()
            assertEquals(3, starts.size)
            assertEquals(3, starts.distinct().size)
            val lower = LocalDate.parse(it.groupValues[2])
            assertTrue(starts.first() >= lower)
            assertMonthlyWindow(lower, starts.last(), starts.toSet())
            monthlyFirst = starts.first()
        }
        step("Then its monthly rule still requests day (\\d+)") {
            val first = requireNotNull(monthlyFirst)
            val frequency = if (monthlyInterval == 1) "month" else "$monthlyInterval months"
            assertMonthlyDetails(first, first, "Every $frequency on day ${it.groupValues[1]}")
        }
        step("Then its monthly rule still requests the (first|second|third|fourth|fifth|last) (Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday)") {
            val prefix = if (monthlyInterval == 1) "Every month" else "Every $monthlyInterval months"
            val first = requireNotNull(monthlyFirst)
            assertMonthlyDetails(first, first, "$prefix on the ${it.groupValues[1]} ${it.groupValues[2]}")
        }
        step("Given the owner opened event creation with \\+ for Course from (\\d{4}-\\d{2}-\\d{2})") {
            val lower = LocalDate.parse(it.groupValues[1])
            month(YearMonth.from(lower)); node("create-event").performClick()
            fill("event-title", "Course"); press("event-all-day-switch"); fill("event-date", lower.toString())
        }
        step("When the owner selects every (\\d+) months on the (first|second|third|fourth|fifth|last) (Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday) without an ending choice and saves") {
            configureMonthly(it.groupValues[1].toInt(), ordinal = it.groupValues[2], weekday = it.groupValues[3])
            saveMonthly()
        }
        step("Then Course has no start from (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            assertMonthlyWindow(LocalDate.parse(it.groupValues[1]), LocalDate.parse(it.groupValues[2]), emptySet())
        }
        step("Then Course first starts on (\\d{4}-\\d{2}-\\d{2})") {
            val first = LocalDate.parse(it.groupValues[1])
            assertMonthlyWindow(first, first, setOf(first))
            monthlyFirst = first
        }
        step("Then Course continues on (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            val dates = listOf(LocalDate.parse(it.groupValues[1]), LocalDate.parse(it.groupValues[2]))
            dates.forEach { day -> assertMonthlyWindow(day, day, setOf(day)) }
            assertMonthlyDetails(requireNotNull(monthlyFirst), requireNotNull(monthlyFirst), "Every 2 months on the first Monday")
        }
        step("Then Course is all-day on exactly (.+) within (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            val dates = Regex("\\d{4}-\\d{2}-\\d{2}").findAll(it.groupValues[1]).map { match -> LocalDate.parse(match.value) }.toList()
            assertEquals(6, dates.size)
            assertMonthlyWindow(LocalDate.parse(it.groupValues[2]), LocalDate.parse(it.groupValues[3]), dates.toSet())
        }
        step("Then its monthly rule still requests day (\\d+) after the clamped months") {
            assertMonthlyDetails(LocalDate.parse("2027-05-31"), LocalDate.parse("2027-05-31"),
                "Every month on day ${it.groupValues[1]}")
        }
        step("Then Course(?: also)? occupies (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            val first = LocalDate.parse(it.groupValues[1]); val last = LocalDate.parse(it.groupValues[2])
            val occupied = generateSequence(first) { day -> day.plusDays(1).takeIf { it <= last } }.toSet()
            assertEquals(3, occupied.size)
            assertMonthlyWindow(first, last, occupied)
            assertMonthlyDetails(first, last, "Every 2 months on the first Monday")
        }
        step("Then each 3-date Month range is one clickable colored bar with one title") {
            val starts = listOf("2027-02-01", "2027-04-05", "2027-06-07", "2027-08-02").map(LocalDate::parse)
            for (first in starts) {
                val last = first.plusDays(2)
                month(YearMonth.from(first))
                assertEquals("Only one visible Course title in $first's weekly bar", 1,
                    ui.onAllNodesWithTag("month-event-title", useUnmergedTree = true).fetchSemanticsNodes().count {
                        it.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("") == "Course"
                    })
                val bars = ui.onAllNodes(SemanticsMatcher("bar for $first") {
                    it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }
                        .matches(Regex("month-bar-\\d+-$first"))
                }, useUnmergedTree = true).fetchSemanticsNodes()
                assertEquals(1, bars.size)
                val bar = bars.single()
                val endCell = node("date-$last").fetchSemanticsNode().boundsInRoot
                assertTrue("Bar must cover $last", bar.boundsInRoot.right >= endCell.center.x)
                val selector = bar.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag]
                val pixels = node(selector).captureToImage().toPixelMap()
                assertEquals(SuiteColors.Accent.toArgb(), pixels[pixels.width - 5, pixels.height / 2].toArgb())
                node(selector).performTouchInput { click(Offset(endCell.center.x - bar.boundsInRoot.left, bar.boundsInRoot.height / 2)) }
                assertAllDayDetails(first.toString(), last.toString())
                node("details-back").performClick()
            }
        }
        step("Then exactly (\\d+) logical Course occurrences exist from (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            val start = LocalDate.parse(it.groupValues[2]); val end = LocalDate.parse(it.groupValues[3])
            val expected = listOf("2027-02-01", "2027-04-05", "2027-06-07", "2027-08-02").map(LocalDate::parse)
            assertEquals(it.groupValues[1].toInt(), expected.size)
            val occupied = expected.flatMap { date -> (0..2).map { offset -> date.plusDays(offset.toLong()) } }.toSet()
            assertMonthlyWindow(start, end, occupied)
            expected.forEach { date -> assertMonthlyDetails(date, date.plusDays(2), "Every 2 months on the first Monday") }
        }
        step("Then Course is absent on (\\d{4}-\\d{2}-\\d{2}), (\\d{4}-\\d{2}-\\d{2}), (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            it.groupValues.drop(1).map(LocalDate::parse).forEach { day -> assertMonthlyWindow(day, day, emptySet()) }
        }
        step("Given the owner opened event creation with \\+ for Course on (\\d{4}-\\d{2}-\\d{2})") {
            display("Day", LocalDate.parse(it.groupValues[1]))
            node("create-event").performClick(); fill("event-title", "Course")
        }
        step("When the owner glides the inline controls to every (\\d+) (days|weeks)") {
            val interval = it.groupValues[1].toInt(); val unit = it.groupValues[2]
            press("event-repeat-row")
            ui.waitUntil(3_000) { present("event-repeat-unit-adjuster") }
            if (unit == "days") {
                node("event-repeat-unit-adjuster").performScrollTo().performTouchInput { swipeUp() }
                node("event-repeat-unit").assertTextEquals("Week")
                node("event-repeat-unit-adjuster").performTouchInput { swipeDown() }
                node("event-repeat-unit").assertTextEquals("Day")
            }
            chooseRepeat(unit, interval)
        }
        step("When the owner cancels a scrolled popup then taps (\\d+) (days|weeks) to apply popup choices immediately") {
            val selected = it.groupValues[1].toInt()
            val unit = it.groupValues[2]
            val max = if (unit == "days") 31 else 5
            val number = node("event-repeat-interval-adjuster")
            number.performTouchInput { click() }
            val other = if (selected == 1) max - 1 else 0
            node("event-repeat-interval-popup-list").performScrollToIndex(other)
            node("event-repeat-interval-popup-cancel").performClick()
            node("event-repeat-interval").assertTextEquals(selected.toString())
            number.performTouchInput { click() }
            node("event-repeat-interval-popup-list").performScrollToIndex(selected - 1)
            node("event-repeat-interval-popup-item-${selected - 1}").performClick()
            node("event-repeat-interval-popup").assertDoesNotExist()
            node("event-repeat-interval").assertTextEquals(selected.toString())
            node("event-repeat-unit-adjuster").performTouchInput { click() }
            val unitIndex = if (unit == "days") 0 else 1
            node("event-repeat-unit-popup-list").performScrollToIndex(unitIndex)
            node("event-repeat-unit-popup-item-$unitIndex").performClick()
            node("event-repeat-unit-popup").assertDoesNotExist()
            node("event-repeat-unit").assertTextEquals(if (unit == "days") "Day" else "Week")
        }
        step("Then the inline number control offers 1 through (\\d+) for (days|weeks)") {
            val max = it.groupValues[1].toInt()
            val control = node("event-repeat-interval-adjuster")
            val property = androidx.compose.ui.semantics.SemanticsProperties.ProgressBarRangeInfo
            val before = control.fetchSemanticsNode().config[property].current
            assertEquals(0f..(max - 1).toFloat(), control.fetchSemanticsNode().config[property].range)
            control.performSemanticsAction(SemanticsActions.SetProgress) { set -> set(0f) }
            node("event-repeat-interval").assertTextEquals("1")
            control.performSemanticsAction(SemanticsActions.SetProgress) { set -> set((max - 1).toFloat()) }
            node("event-repeat-interval").assertTextEquals(max.toString())
            control.performSemanticsAction(SemanticsActions.SetProgress) { set -> set(before) }
        }
        step("Then the editor shows every (\\d+) (days|weeks) without a text input or popup left open") {
            node("event-repeat-interval").assertTextEquals(it.groupValues[1])
            node("event-repeat-unit").assertTextEquals(if (it.groupValues[2] == "days") "Day" else "Week")
            assertFalse(node("event-repeat-interval-adjuster").fetchSemanticsNode().config.contains(SemanticsActions.SetText))
            node("event-repeat-interval-popup").assertDoesNotExist()
            node("event-repeat-unit-popup").assertDoesNotExist()
            node("event-editor").assertExists()
        }
        step("When the owner chooses daily recurrence without choosing an end") { press("event-repeat-row") }
        step("Then no ending count or date control is offered in the editor") {
            for (tag in listOf("event-repeat-ending-never", "event-repeat-ending-date", "event-repeat-ending-count",
                    "event-repeat-until", "event-repeat-count")) node(tag).assertDoesNotExist()
            node("event-repeat-interval").assertTextEquals("1")
        }
        step("When the owner chooses daily recurrence and saves without an end date") {
            press("event-repeat-row"); fill("event-hour", "09:00"); press("event-save")
            node("event-editor").assertDoesNotExist()
        }
        step("Then Course starts at 09:00 on (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            courseAt(LocalDate.parse(it.groupValues[1]), true); courseAt(LocalDate.parse(it.groupValues[2]), true)
        }
        step("Then no ending date is shown in the recurrence details") {
            openEvent("09:00  Course")
            node("details-recurrence").assertTextEquals("Every day")
        }
        step("Then no event named Course exists") { assertFalse(label("Course")) }
        step("Then each occurrence has a saved end at 11:00 on its starting date") {
            for (date in courseStarts) courseDetails(date, "11:00")
        }
        step("Then each occurrence lasts 120 elapsed minutes") { assertCourseDurations(120L) }
        step("Given Remove is (all-day|timed) on (\\d{4}-\\d{2}-\\d{2})") {
            createFixture("Remove", it.groupValues[2], "", if (it.groupValues[1] == "timed") "09:30" else null)
        }
        step("Given Keep is all-day on (\\d{4}-\\d{2}-\\d{2}) with description (.+)") {
            createFixture("Keep", it.groupValues[1], it.groupValues[2], null)
        }
        step("When the owner deletes Remove and confirms") {
            openEvent("Remove")
            node("details-title").assertTextEquals("Remove")
            node("details-delete").performClick(); node("details-delete-question").assertExists()
            node("details-delete-confirm").performClick()
            node("event-details").assertDoesNotExist()
        }
        step("Then Remove is absent from Month, Week and Day for (\\d{4}-\\d{2}-\\d{2})") {
            val date = LocalDate.parse(it.groupValues[1])
            for (view in listOf("Month", "Week", "Day")) {
                display(view, date)
                assertFalse("Remove remains in $view", label("Remove"))
            }
        }
        step("Then Keep is still available with description (.+)") {
            openEvent("Keep")
            node("details-title").assertTextEquals("Keep")
            node("details-description").assertTextEquals(it.groupValues[1])
        }
        step("Given Course repeats daily at 09:00 from (\\d{4}-\\d{2}-\\d{2}) without an ending(?: choice)? with description (.+)") {
            createCourse(it.groupValues[1], "1", "days", description = it.groupValues[2])
        }
        step("When the owner deletes the occurrence on (\\d{4}-\\d{2}-\\d{2}) with scope (this occurrence|whole series) and confirms") {
            val date = LocalDate.parse(it.groupValues[1]); courseAt(date, true)
            openEvent("09:00  Course")
            node("details-description").assertTextEquals("Base")
            deleteScope(it.groupValues[2]); node("details-delete-confirm").performClick()
            node("event-details").assertDoesNotExist()
        }
        step("When the owner requests deletion from (\\d{4}-\\d{2}-\\d{2}) with scope (this occurrence|whole series) but cancels before confirmation") {
            courseAt(LocalDate.parse(it.groupValues[1]), true)
            openEvent("09:00  Course")
            deleteScope(it.groupValues[2]); node("details-delete-cancel").performClick()
            node("details-delete-question").assertDoesNotExist()
            node("details-back").performClick()
        }
        step("Then exactly (\\d+) Course starts remain from (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            var found = 0
            var day = LocalDate.parse(it.groupValues[2]); val end = LocalDate.parse(it.groupValues[3])
            while (day <= end) {
                display("Day", day)
                found += ui.onAllNodesWithText("09:00  Course", substring = true, useUnmergedTree = true).fetchSemanticsNodes().size
                day = day.plusDays(1)
            }
            assertEquals(it.groupValues[1].toInt(), found)
        }
        step("Then the (\\d{4}-\\d{2}-\\d{2}) occurrence is (present|absent)") {
            courseAt(LocalDate.parse(it.groupValues[1]), it.groupValues[2] == "present")
        }
        step("Then Course still starts at 09:00 on (\\d{4}-\\d{2}-\\d{2})") { courseAt(LocalDate.parse(it.groupValues[1]), true) }
        step("Then Course still starts at 09:00 on each date from (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            var day = LocalDate.parse(it.groupValues[1]); val end = LocalDate.parse(it.groupValues[2])
            while (day <= end) { courseAt(day, true); day = day.plusDays(1) }
        }
        step("When the owner leaves June and returns to (\\d{4}-\\d{2}-\\d{2})") {
            display("Day", LocalDate.parse("2027-07-01"))
            display("Day", LocalDate.parse(it.groupValues[1]))
        }
        step("Then Course is absent on (\\d{4}-\\d{2}-\\d{2}) but present on (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            courseAt(LocalDate.parse(it.groupValues[1]), false)
            courseAt(LocalDate.parse(it.groupValues[2]), true)
            courseAt(LocalDate.parse(it.groupValues[3]), true)
        }
        step("Given Picnic is all-day on (\\d{4}-\\d{2}-\\d{2}) with description (.+)") {
            createFixture("Picnic", it.groupValues[1], it.groupValues[2], null)
        }
        step("Given (Dentist|Alpha|Beta) starts at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) with description (.+)") {
            createFixture(it.groupValues[1], it.groupValues[3], it.groupValues[4], it.groupValues[2])
        }
        step("Given the owner created the 18 all-day events E01 through E18 on (\\d{4}-\\d{2}-\\d{2})") {
            (1..18).forEach { number -> createFixture("E%02d".format(Locale.US, number), it.groupValues[1], "", null) }
        }
        step("When the owner opens (Week|Day) for (\\d{4}-\\d{2}-\\d{2})") {
            displayView = it.groupValues[1]; displayDate = LocalDate.parse(it.groupValues[2])
            if (displayView == "Week") {
                month(YearMonth.from(displayDate)); choose("Week"); node("day-header-$displayDate").assertExists()
            } else display(displayView, displayDate)
        }
        step("Then Picnic and Dentist are represented on (\\d{4}-\\d{2}-\\d{2})") {
            val date = it.groupValues[1]
            if (displayView == "Month") {
                ui.waitUntil(5_000) { monthTitles(date).containsAll(listOf("Picnic", "Dentist")) }
                val visible = monthTitles(date)
                for (title in listOf("Picnic", "Dentist"))
                    assertTrue("$title has no colored bar covering $date", title in visible)
            } else for (title in listOf("Picnic", "Dentist")) assertTrue("$title is missing in $displayView", label(title))
        }
        step("Then neither event is represented on (\\d{4}-\\d{2}-\\d{2}) or (\\d{4}-\\d{2}-\\d{2})") {
            for (date in it.groupValues.drop(1)) {
                display("Day", LocalDate.parse(date))
                assertFalse("Neighbour $date must not show Picnic or Dentist", label("Picnic") || label("Dentist"))
            }
            if (displayView == "Week") {
                month(YearMonth.from(displayDate)); choose("Week"); node("day-header-$displayDate").assertExists()
            } else display(displayView, displayDate)
        }
        step("Then both events can be opened from the representation at (\\d{2}:\\d{2})") {
            for (title in listOf("Alpha", "Beta")) {
                val match = ui.onAllNodesWithText("${it.groupValues[1]}  $title", substring = true, useUnmergedTree = true)
                assertEquals("$title must have its own representation", 1, match.fetchSemanticsNodes().size)
                match[0].assertHasClickAction().performScrollTo()
            }
        }
        step("Then (Alpha|Beta) details show description (First|Second)") {
            if (present("event-details")) node("details-back").performClick()
            ui.onNodeWithText("09:30  ${it.groupValues[1]}", substring = true, useUnmergedTree = true)
                .performScrollTo().performClick()
            node("details-title").assertTextEquals(it.groupValues[1])
            node("details-description").assertTextEquals(it.groupValues[2])
        }
        step("Then the date cell shows at least one of those event titles") {
            assertTrue("At least one E title must be visible", monthTitles("2027-02-06").isNotEmpty())
        }
        step("Then its visible titles and any \\+N overflow account for exactly 18 distinct events") {
            val day = "2027-02-06"
            var observed = emptyList<String>() to 0
            ui.waitUntil(5_000) {
                val snapshot = monthSnapshot(day)
                if (snapshot.first.isNotEmpty() && snapshot.first.size + snapshot.second == 18) {
                    observed = snapshot; true
                } else false
            }
            val (visible, hidden) = observed
            assertEquals(visible.size, visible.distinct().size)
            assertTrue(visible.all { it.matches(Regex("E(0[1-9]|1[0-8])")) })
            assertEquals(18, visible.size + hidden)
            if (hidden == 0) node("overflow-$day").assertDoesNotExist()
        }
        step("Then an overflow control is shown whenever any of those titles are hidden") {
            if (monthTitles("2027-02-06").size < 18) node("overflow-2027-02-06").assertHasClickAction()
        }
        step("When the owner opens the full day using overflow if present or the date cell otherwise") {
            if (present("overflow-2027-02-06")) node("overflow-2027-02-06").performClick()
            else node("number-2027-02-06").performClick()
            check(present("view-Day")) { "Overflow/date tap did not reach Day: ${ui.onRoot(useUnmergedTree = true).printToString()}" }
        }
        step("Then Day displays (\\d{4}-\\d{2}-\\d{2})") { node("view-Day").assertExists(); node("day-header-${it.groupValues[1]}").assertExists() }
        step("Then every event E01 through E18 can be opened exactly once from that day") {
            for (number in 1..18) {
                val title = "E%02d".format(Locale.US, number)
                val matches = ui.onAllNodesWithText("All day  $title", substring = true, useUnmergedTree = true)
                assertEquals("$title must have exactly one public Day entry", 1, matches.fetchSemanticsNodes().size)
                matches[0].performScrollTo().performClick()
                node("details-title").assertTextEquals(title)
                node("details-back").performClick()
            }
        }
        step("Given (Month|Week|Day) displays the period containing (\\d{4}-\\d{2}-\\d{2})") { display(it.groupValues[1], LocalDate.parse(it.groupValues[2])) }
        step("Given the owner opened event creation with \\+ for (?:(Dentist|Picnic) on )?(\\d{4}-\\d{2}-\\d{2})") {
            display("Day", LocalDate.parse(it.groupValues[2])); node("create-event").performClick()
            if (it.groupValues[1].isNotEmpty()) fill("event-title", it.groupValues[1])
        }
        step("Given the owner opened event creation with \\+") { node("create-event").performClick() }
        step("Given the draft is Draft at 10:00 on 2027-02-06 with description Unsaved") { draft("Draft", "2027-02-06", "Unsaved", "10:00") }
        step("When the owner opens event creation with \\+") { node("create-event").performClick() }
        step("When the owner leaves the initial timed hours unchanged") { node("event-all-day-switch").assertIsOff() }
        step("Then the proposed interval is 2027-02-06 08:00 to 09:00 in UTC") {
            node("event-hour").assertTextEquals("08:00"); node("event-end-hour").assertTextEquals("09:00")
            node("event-date").assertTextEquals(eventEditorDateLabel("2027-02-06", environment.locale, LocalDate.now(environment.clock), true))
            node("event-end-date").assertTextEquals(eventEditorDateLabel("2027-02-06", environment.locale, LocalDate.now(environment.clock), true))
        }
        step("When the owner saves Dentist with the initial interval") { press("event-save") }
        step("Then the start and end dates are (.+)") {
            val shown = eventEditorDateLabel(it.groupValues[1], environment.locale, LocalDate.now(environment.clock), true)
            node("event-date").assertTextEquals(shown); node("event-end-date").assertTextEquals(shown)
        }
        step("Then the title and description are empty") { node("event-title").assertTextEquals(""); node("event-description").assertTextEquals("") }
        step("Then timed mode with initial 08:00 and 09:00 and no repetition is selected") {
            node("event-all-day-switch").assertIsOff(); node("event-repeat").assertTextEquals("Does not repeat")
            node("event-hour").assertTextEquals("08:00"); node("event-end-hour").assertTextEquals("09:00")
        }
        step("Then the start and end dates can be selected from date pickers") {
            node("event-date").assertHasClickAction(); node("event-end-date").assertHasClickAction()
        }
        step("When the owner creates Picnic with \\+ as all-day on 2027-02-06 with description Bring papers") {
            node("create-event").performClick(); draft("Picnic", "2027-02-06", "Bring papers", null); press("event-save")
        }
        step("When the owner opens \\+ and chooses Dentist at 09:30 on 2027-02-06 without a description") {
            node("create-event").performClick(); draft("Dentist", "2027-02-06", "", "09:30")
        }
        step("Then the proposed end is 2027-02-06 10:30 in UTC") {
            node("event-end-date").assertTextEquals(eventEditorDateLabel("2027-02-06", environment.locale, LocalDate.now(environment.clock), true))
            node("event-end-hour").assertTextEquals("10:30")
        }
        step("Then the event end date and time can be changed") {
            node("event-end-date").assertHasClickAction(); node("event-end-hour").assertHasClickAction()
        }
        step("When the owner saves Dentist without changing the proposed end") { press("event-save") }
        step("Then (Month|Week|Day) displays the period containing (.+)") {
            if (present("event-editor")) {
                val error = if (present("event-error")) node("event-error").printToString() else "no error"
                throw AssertionError("Editor remained open after Save: $error; editor=${node("event-editor").printToString()}")
            }
            node("view-${it.groupValues[1]}").assertExists()
            val d = it.groupValues[2]
            if (it.groupValues[1] == "Month") node("date-$d").assertExists()
            else node("day-header-$d").assertExists()
        }
        step("Then (Picnic|Dentist) is represented (?:at (\\d{2}:\\d{2}) )?on (\\d{4}-\\d{2}-\\d{2})") {
            val title = it.groupValues[1]; val hour = it.groupValues[2]; val date = it.groupValues[3]
            if (hour.isNotEmpty()) {
                zoneDisplayHour = hour; zoneDisplayDate = date
                assertDisplayedTimed(date, title, hour)
            } else {
                assertTrue("Event title should be visible", label(title))
                node(if (present("view-Month")) "date-$date" else "day-header-$date").assertExists()
            }
        }
        step("When the owner opens (Picnic|Dentist|Night) details") {
            if (present("event-details")) node("details-back").performClick()
            openEvent(it.groupValues[1])
            node("event-details").assertExists()
        }
        step("Then the details show title Picnic and description Bring papers") { node("details-title").assertTextEquals("Picnic"); node("details-description").assertTextEquals("Bring papers") }
        step("Then the details show an all-day range from (.+) through (.+) without requested hours") {
            assertAllDayDetails(it.groupValues[1], it.groupValues[2])
        }
        step("Then the details omit a blank description") { node("details-description").assertDoesNotExist() }
        step("Then the computed interval is (.+) (.+) to (.+) (.+) in UTC") {
            ensureTimedDetails(it.groupValues[1], it.groupValues[2])
            assertTimedDetails(it.groupValues[1], it.groupValues[2], it.groupValues[3], it.groupValues[4])
        }
        step("Then the saved interval is (.+) (.+) to (.+) (.+) in UTC") {
            ensureTimedDetails(it.groupValues[1], it.groupValues[2])
            assertTimedDetails(it.groupValues[1], it.groupValues[2], it.groupValues[3], it.groupValues[4])
        }
        step("Then the (?:computed|saved) duration is (\\d+) elapsed minutes") {
            assertEquals(it.groupValues[1].toLong(), detailsDurationMinutes())
        }
        step("Then no sign-in, network or shared Android calendar is required") { node("event-details").assertExists() }
        step("When the owner attempts to save a timed event at 09:30 with title input (empty|three spaces)") {
            draft(if (it.groupValues[1] == "empty") "" else "   ", "2027-02-06", "", "09:30"); press("event-save")
        }
        step("Then the editor remains open and identifies the title as required") { node("event-editor").assertExists(); node("event-error").assertTextContains("Title is required") }
        step("When the owner abandons the editor(?: using (Cancel|system Back|X))?") {
            if (it.groupValues.getOrNull(1) == "system Back") {
                ui.waitForIdle()
                val descriptor = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("input keyevent KEYCODE_BACK")
                android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { stream -> while (stream.read() != -1) { } }
                ui.waitForIdle()
                if (present("event-editor")) {
                    val again = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("input keyevent KEYCODE_BACK")
                    android.os.ParcelFileDescriptor.AutoCloseInputStream(again).use { stream -> while (stream.read() != -1) { } }
                    ui.waitForIdle()
                }
            } else press(if (it.groupValues.getOrNull(1) == "X") "event-close" else "event-cancel")
        }
        step("Then no event was created on (.+)") {
            display("Day", LocalDate.parse(it.groupValues[1]));
            assertFalse(label("Dentist") || label("Picnic") || label("Draft"))
        }
        step("When the owner navigates to (\\d{4}-\\d{2}-\\d{2})") { display("Day", LocalDate.parse(it.groupValues[1])) }
        step("Then no event named Draft exists") { assertFalse(label("Draft")) }
        step("When the owner opens Month for (.+)") {
            displayView = "Month"; displayDate = LocalDate.parse(it.groupValues[1]); month(YearMonth.from(displayDate))
        }
        step("Then the \\+ control is to the right of the Today control") {
            assertTrue(node("create-event").fetchSemanticsNode().boundsInRoot.left >= node("today").fetchSemanticsNode().boundsInRoot.right)
        }
        step("Then an X control is available in the editor") { node("event-close").assertHasClickAction() }
        step("When the owner taps X") { press("event-close") }
        step("Then the editor closes without saving") { node("event-editor").assertDoesNotExist(); assertFalse(label("Night") || label("Picnic")) }
        step("When the owner creates Night with \\+ from 2027-02-06 23:30 through 2027-02-07 01:15 in UTC") {
            node("create-event").performClick(); draft("Night", "2027-02-06", "", "23:30")
            fill("event-end-date", "2027-02-07"); fill("event-end-hour", "01:15"); press("event-save")
        }
        step("When the owner returns to the calendar and visits 2027-02-06 and 2027-02-07") {
            node("details-back").performClick()
            display("Day", LocalDate.parse("2027-02-06"))
            val first = ui.onAllNodes(SemanticsMatcher("event tag") { it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }.matches(Regex("event-\\d+")) }, useUnmergedTree = true).fetchSemanticsNodes().map { it.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag] }
            display("Day", LocalDate.parse("2027-02-07"))
            val second = ui.onAllNodes(SemanticsMatcher("event tag") { it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.TestTag) { "" }.matches(Regex("event-\\d+")) }, useUnmergedTree = true).fetchSemanticsNodes().map { it.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag] }
            fragmentEvidence = "first=$first, second=$second, firstDate=2027-02-06, lastDate=2027-02-07"
            matchingFragments = first.distinct().size == 1 && second.distinct() == first.distinct() && label("Night")
        }
        step("Then Night is one event visible on both dates") { assertTrue("Both date fragments must point to one event: $fragmentEvidence", matchingFragments) }
        step("When the owner creates Picnic with \\+ as all-day from 2027-02-06 through 2027-02-08") {
            node("create-event").performClick(); draft("Picnic", "2027-02-06", "", null)
            fill("event-end-date", "2027-02-08"); press("event-save")
        }
        step("Then Picnic is represented on 2027-02-06, 2027-02-07 and 2027-02-08") {
            for (day in 6..8) assertEquals("Picnic bar on February $day", listOf("Picnic"), monthTitles("2027-02-0$day"))
        }
        step("Then Picnic is absent on 2027-02-05 and 2027-02-09") {
            for (day in listOf(5, 9)) assertFalse("Picnic bar on February $day", "Picnic" in monthTitles("2027-02-0$day"))
        }
        step("When the owner opens Picnic for editing") {
            if (!present("event-details")) openEvent("Picnic")
            node("details-edit").performClick()
        }
        step("Then the end date can be changed without adding a time") {
            node("event-end-date").assertHasClickAction(); node("event-end-hour").assertDoesNotExist()
        }
        step("When the owner chooses start 2027-02-06 09:30 and end (.+) (.+) in UTC and attempts to save") {
            draft("Dentist", "2027-02-06", "", "09:30")
            fill("event-end-date", it.groupValues[1]); fill("event-end-hour", it.groupValues[2]); press("event-save")
        }
        step("Then the editor identifies that the end must follow the start") { node("event-error").assertTextEquals("End must follow start; check dates and hours") }
        step("When the owner selects an all-day end date of 2027-02-05 and attempts to save") {
            press("event-all-day-switch"); fill("event-end-date", "2027-02-05"); press("event-save")
        }
        step("Then the editor identifies that the all-day end date must not precede the start") { node("event-error").assertTextContains("End date must not precede start") }
        step("Then (Dentist|Picnic) is not saved") {
            display("Day", LocalDate.parse("2027-02-06")); assertFalse(label(it.groupValues[1]))
        }
        step("When the owner taps an empty time slot at 09:30 on 2027-02-06") { node("time-viewport").performTouchInput { click() } }
        step("Then (Day|Week) remains active with no event editor open") { node("view-${it.groupValues[1]}").assertExists(); node("event-editor").assertDoesNotExist() }

        // F05 uses the same generated Gherkin/Compose runner; fixtures and observations stay on public UI.
        step("When the owner edits Dentist to Consultation at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) with description (.+) and saves") {
            openTimedAt("2027-02-06", "Dentist", "09:30"); press("details-edit")
            fill("event-title", "Consultation"); fill("event-description", it.groupValues[3])
            fill("event-date", it.groupValues[2]); fill("event-hour", it.groupValues[1]); press("event-save")
            node("event-editor").assertDoesNotExist()
        }
        step("Then Consultation is represented at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2})") {
            display("Day", LocalDate.parse(it.groupValues[2]))
            assertEquals(1, ui.onAllNodesWithText("${it.groupValues[1]}  Consultation", substring = true,
                useUnmergedTree = true).fetchSemanticsNodes().size)
        }
        step("Then its details show description (.+)") {
            openTimedAt("2027-02-07", "Consultation", "11:00")
            node("details-description").assertTextEquals(it.groupValues[1])
        }
        step("Then no event named Dentist exists") {
            if (present("event-details")) press("details-back")
            for (day in 6..7) { display("Day", LocalDate.of(2027, 2, day)); assertFalse(label("Dentist")) }
        }
        step("Then exactly (\\d+) event exists from (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            val start = LocalDate.parse(it.groupValues[2]); val end = LocalDate.parse(it.groupValues[3])
            var count = 0; var day = start
            while (day <= end) {
                display("Day", day)
                count += ui.onAllNodesWithText("Consultation", substring = true, useUnmergedTree = true)
                    .fetchSemanticsNodes().count { it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }.joinToString("").contains("Consultation") }
                day = day.plusDays(1)
            }
            assertEquals(it.groupValues[1].toInt(), count)
        }
        step("Given Switch is (all-day|timed) on (\\d{4}-\\d{2}-\\d{2})") {
            createFixture("Switch", it.groupValues[2], "", if (it.groupValues[1] == "timed") "09:30" else null)
        }
        step("When the owner changes Switch to (all-day|timed), choosing 09:00 if timed") {
            if (present("event-details")) press("details-back")
            display("Day", LocalDate.parse("2027-02-06"))
            openEvent("Switch"); press("details-edit"); press("event-all-day-switch")
            if (it.groupValues[1] == "timed") fill("event-hour", "09:00")
        }
        step("Then the end controls match (editable date and time with one-hour initial end|editable inclusive date without an hour)") {
            node("event-end-date").assertHasClickAction()
            if (it.groupValues[1].contains("time")) node("event-end-hour").assertTextEquals("10:00")
            else node("event-end-hour").assertDoesNotExist()
        }
        step("When the owner saves Switch") { press("event-save"); node("event-editor").assertDoesNotExist() }
        step("Then Switch details show (all-day|timed) on (\\d{4}-\\d{2}-\\d{2})") {
            display("Day", LocalDate.parse(it.groupValues[2])); openEvent("Switch")
            assertDetailsDates(it.groupValues[2], it.groupValues[2])
            node("details-time").assertTextEquals(if (it.groupValues[1] == "all-day") "All day" else "09:00 – 10:00")
            press("details-back")
        }
        step("Then exactly (\\d+) event named Switch exists") {
            assertEquals(it.groupValues[1].toInt(), ui.onAllNodesWithText("Switch", substring = true,
                useUnmergedTree = true).fetchSemanticsNodes().size)
        }
        step("When the owner changes only Dentist end to (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) and saves") {
            openTimedAt("2027-02-06", "Dentist", "09:30"); press("details-edit")
            fill("event-end-date", it.groupValues[1]); fill("event-end-hour", it.groupValues[2]); press("event-save")
            node("event-editor").assertDoesNotExist()
            openTimedAt("2027-02-06", "Dentist", "09:30")
        }
        step("Then Dentist remains one event with description (.+)") {
            node("details-title").assertTextEquals("Dentist"); node("details-description").assertTextEquals(it.groupValues[1])
        }
        step("Then the event is represented on (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            if (present("event-details")) press("details-back")
            for (date in it.groupValues.drop(1)) {
                display("Day", LocalDate.parse(date)); assertTrue(label("Dentist"))
            }
        }
        step("Given the Course exception fixture is prepared") { prepareCourseExceptions() }
        step("When the owner edits only the occurrence originally on (\\d{4}-\\d{2}-\\d{2}) to (.+) at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) with description (.+) and saves") {
            editTimedAt(it.groupValues[1], "this occurrence")
            fill("event-title", it.groupValues[2]); fill("event-description", it.groupValues[5])
            fill("event-date", it.groupValues[4]); fill("event-hour", it.groupValues[3]); press("event-save")
            node("event-editor").assertDoesNotExist()
        }
        step("Then no Course occurrence starts on (\\d{4}-\\d{2}-\\d{2})") {
            courseAt(LocalDate.parse(it.groupValues[1]), false)
        }
        step("Then Custom starts at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) with description (.+)") {
            assertTimedAt(it.groupValues[2], "Custom", it.groupValues[3], it.groupValues[1])
        }
        step("Then Course starts at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}), (\\d{4}-\\d{2}-\\d{2}), (\\d{4}-\\d{2}-\\d{2}), (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            for (date in it.groupValues.drop(2)) courseAt(LocalDate.parse(date), true, it.groupValues[1])
        }
        step("Then Course continues at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2})") {
            courseAt(LocalDate.parse(it.groupValues[2]), true, it.groupValues[1])
        }
        step("When the owner changes the series title to (.+) and description to (.+) with scope (whole series|this and future) from (\\d{4}-\\d{2}-\\d{2}) and saves") {
            editTimedAt(it.groupValues[4], it.groupValues[3], hour = "11:00")
            fill("event-title", it.groupValues[1]); fill("event-description", it.groupValues[2]); press("event-save")
            node("event-editor").assertDoesNotExist()
        }
        step("Then the (\\d{4}-\\d{2}-\\d{2}) occurrence has title (.+) and description (.+) at (\\d{2}:\\d{2})") {
            assertTimedAt(it.groupValues[1], it.groupValues[2], it.groupValues[3], it.groupValues[4])
        }
        step("Then the (\\d{4}-\\d{2}-\\d{2}) occurrence keeps title (.+) and description (.+) at (\\d{2}:\\d{2})") {
            assertTimedAt(it.groupValues[1], it.groupValues[2], it.groupValues[3], it.groupValues[4])
        }
        step("Then the (\\d{4}-\\d{2}-\\d{2}) occurrence inherits title (.+) and description (.+) but stays at (\\d{2}:\\d{2})") {
            assertTimedAt(it.groupValues[1], it.groupValues[2], it.groupValues[3], it.groupValues[4])
        }
        step("Then the (\\d{4}-\\d{2}-\\d{2}) occurrence remains deleted") {
            courseAt(LocalDate.parse(it.groupValues[1]), false)
        }
        step("Then the renamed original series continues on (\\d{4}-\\d{2}-\\d{2}) at (\\d{2}:\\d{2}) with description (.+)") {
            assertTimedAt(it.groupValues[1], "Renamed", it.groupValues[3], it.groupValues[2])
        }
        step("When the owner changes the series time to (\\d{2}:\\d{2}) with scope (whole series|this and future) from (\\d{4}-\\d{2}-\\d{2}) and attempts to save") {
            editTimedAt(it.groupValues[3], it.groupValues[2], hour = "11:00")
            fill("event-hour", it.groupValues[1]); press("event-save")
            node("event-reset-warning").assertExists()
        }
        step("Then a warning identifies that affected individual modifications will reset and deleted occurrences may return") {
            node("event-reset-message").assertTextContains("deleted occurrences may return", substring = true)
        }
        step("When the owner confirms the reset") {
            node("event-reset-confirm").performClick(); node("event-editor").assertDoesNotExist()
        }
        step("Then the (\\d{4}-\\d{2}-\\d{2}) occurrence starts at (\\d{2}:\\d{2})") {
            openTimedAt(it.groupValues[1], "Course", it.groupValues[2]); press("details-back")
        }
        step("Then the (\\d{4}-\\d{2}-\\d{2}) occurrence has title (\\S+) at (\\d{2}:\\d{2})") {
            openTimedAt(it.groupValues[1], it.groupValues[2], it.groupValues[3]); press("details-back")
        }
        step("Then Course starts at 10:00 on (\\d{4}-\\d{2}-\\d{2}), (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            for (date in it.groupValues.drop(1)) courseAt(LocalDate.parse(date), true, "10:00")
        }
        step("Then no affected occurrence remains at (\\d{2}:\\d{2})") {
            for (day in 1..7) {
                display("Day", LocalDate.of(2027, 6, day))
                assertEquals(0, ui.onAllNodesWithText("${it.groupValues[1]}  Course", substring = true,
                    useUnmergedTree = true).fetchSemanticsNodes().size)
            }
        }
        step("Then Course continues at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            for (date in it.groupValues.drop(2)) courseAt(LocalDate.parse(date), true, it.groupValues[1])
        }
        step("When the owner cancels the reset warning and abandons the editor") {
            node("event-reset-cancel").performClick(); node("event-reset-warning").assertDoesNotExist()
            press("event-close"); node("event-editor").assertDoesNotExist()
        }
        step("Then the Course exception fixture remains unchanged") { assertCourseFixtureUnchanged() }
        step("When the owner changes the recurrence interval to (\\d+) days with scope (whole series|this and future) from (\\d{4}-\\d{2}-\\d{2}) and saves without an ending choice") {
            editTimedAt(it.groupValues[3], it.groupValues[2])
            node("event-repeat-interval-adjuster").performSemanticsAction(SemanticsActions.SetProgress) {
                set -> set((it.groupValues[1].toInt() - 1).toFloat())
            }
            node("event-repeat-interval").assertTextEquals(it.groupValues[1]); press("event-save")
            node("event-editor").assertDoesNotExist()
        }
        step("When the owner changes the recurrence from daily to weekly with scope this and future from (\\d{4}-\\d{2}-\\d{2}) and saves without an ending choice") {
            editTimedAt(it.groupValues[1], "this and future")
            node("event-repeat-unit-adjuster").performSemanticsAction(SemanticsActions.SetProgress) { set -> set(1f) }
            node("event-repeat-unit").assertTextEquals("Week"); press("event-save")
            node("event-editor").assertDoesNotExist()
        }
        step("Then Course starts at (\\d{2}:\\d{2}) on exactly (.+) from (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            val wanted = Regex("\\d{4}-\\d{2}-\\d{2}").findAll(it.groupValues[2]).map { match -> match.value }.toList()
            var date = LocalDate.parse(it.groupValues[3]); val end = LocalDate.parse(it.groupValues[4]); val actual = mutableListOf<String>()
            while (date <= end) {
                display("Day", date)
                val matches = ui.onAllNodesWithText("${it.groupValues[1]}  Course", substring = true,
                    useUnmergedTree = true).fetchSemanticsNodes()
                repeat(matches.size) { actual += date.toString() }
                date = date.plusDays(1)
            }
            assertEquals(wanted, actual)
        }
        step("Then no Course occurrence starts on (\\d{4}-\\d{2}-\\d{2}) or (\\d{4}-\\d{2}-\\d{2})") {
            for (date in it.groupValues.drop(1)) courseAt(LocalDate.parse(date), false)
        }
        step("When the owner changes series field (starting date|end date|end time|mode|recurrence interval) to (.+) with scope whole series from (\\d{4}-\\d{2}-\\d{2}) and attempts to save") {
            editTimedAt(it.groupValues[3], "whole series", hour = "11:00")
            when (it.groupValues[1]) {
                "starting date" -> fill("event-date", it.groupValues[2])
                "end date" -> fill("event-end-date", it.groupValues[2])
                "end time" -> fill("event-end-hour", it.groupValues[2])
                "mode" -> press("event-all-day-switch")
                "recurrence interval" -> node("event-repeat-interval-adjuster")
                    .performSemanticsAction(SemanticsActions.SetProgress) { set -> set(1f) }
            }
            press("event-save"); node("event-reset-warning").assertExists()
        }
        registerZoneSteps()
    }

    private fun registerZoneSteps() {
        // F07 action/assertion handlers share the existing parse-gherkin runner and injected UI environment.
        step("(?:Given|When) the owner changes the phone time zone to (America/New_York|Asia/Tokyo|Pacific/Honolulu|Pacific/Kiritimati|UTC)") {
            if (present("event-details")) press("details-back")
            changeDisplayZone(it.groupValues[1])
        }
        step("When the owner opens Dentist for editing") {
            openTimedAt(zoneDisplayDate, "Dentist", zoneDisplayHour)
            node("details-edit").performClick()
        }
        step("Then the editing date and hour are (\\d{4}-\\d{2}-\\d{2}) and (\\d{2}:\\d{2})") {
            node("event-date").assertTextEquals(eventEditorDateLabel(it.groupValues[1], environment.locale,
                LocalDate.now(environment.clock), true))
            node("event-hour").assertTextEquals(it.groupValues[2])
        }
        step("Then the editing zone is identified as (.+)") {
            node("event-zone").assertTextEquals("Time zone: ${it.groupValues[1]}")
        }
        step("Given Course starts at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) every (\\d+) weeks without an ending choice") {
            assertEquals("09:00", it.groupValues[1])
            createCourse(it.groupValues[2], it.groupValues[3], "weeks")
        }
        step("Then Course is represented at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2})") {
            assertDisplayedTimed(it.groupValues[2], "Course", it.groupValues[1])
        }
        step("Then Course is represented at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            for (date in it.groupValues.drop(2)) assertDisplayedTimed(date, "Course", it.groupValues[1])
        }
        step("When the owner inspects each of those four occurrences for editing without saving") {
            zoneDurations.clear(); zoneEditingEvidence.clear()
            for ((date, hour) in listOf("2027-03-21" to "04:00", "2027-03-28" to "03:00",
                    "2027-04-04" to "03:00", "2027-04-11" to "03:00")) {
                openTimedAt(date, "Course", hour)
                zoneDurations += detailsDurationMinutes()
                node("details-edit").performClick(); node("details-edit-occurrence").performClick()
                zoneEditingEvidence += node("event-hour").fetchSemanticsNode()
                    .config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text to
                    node("event-zone").fetchSemanticsNode()
                        .config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("")
                press("event-cancel")
            }
        }
        step("Then each occurrence still requests (\\d{2}:\\d{2}) in (.+)") {
            assertEquals(4, zoneEditingEvidence.size)
            assertTrue(zoneEditingEvidence.all { (hour, zone) -> hour == it.groupValues[1] &&
                zone == "Time zone: ${it.groupValues[2]}" })
        }
        step("Then each computed duration is (\\d+) elapsed minutes") {
            assertEquals(4, zoneDurations.size)
            assertTrue(zoneDurations.all { duration -> duration == it.groupValues[1].toLong() })
        }
        step("Then Picnic is all-day on (\\d{4}-\\d{2}-\\d{2})") {
            display("Day", LocalDate.parse(it.groupValues[1]))
            assertEquals(1, ui.onAllNodesWithText("All day  Picnic", substring = true,
                useUnmergedTree = true).fetchSemanticsNodes().size)
        }
        step("Then Picnic is not represented on (\\d{4}-\\d{2}-\\d{2}) or (\\d{4}-\\d{2}-\\d{2})") {
            for (date in it.groupValues.drop(1)) {
                display("Day", LocalDate.parse(date)); assertFalse(label("Picnic"))
            }
        }
        step("When the owner edits Picnic to timed at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) and saves") {
            display("Day", LocalDate.parse(it.groupValues[2]))
            openEvent("Picnic"); node("details-edit").performClick()
            press("event-all-day-switch"); fill("event-hour", it.groupValues[1]); press("event-save")
            node("event-editor").assertDoesNotExist()
        }
        step("Then exactly (\\d+) event named Picnic exists") {
            var count = 0
            for (date in listOf("2027-01-14", "2027-01-15", "2027-01-16")) {
                display("Day", LocalDate.parse(date))
                count += ui.onAllNodesWithText("Picnic", substring = true, useUnmergedTree = true)
                    .fetchSemanticsNodes().size
            }
            assertEquals(it.groupValues[1].toInt(), count)
        }
        step("When the owner selects daily recurrence at (\\d{2}:\\d{2}) without an ending choice") {
            if (!present("event-hour")) press("event-all-day-switch")
            fill("event-hour", it.groupValues[1]); press("event-repeat-row")
            node("event-repeat-interval").assertTextEquals("1")
            node("event-repeat-ending-count").assertDoesNotExist()
        }
        step("Then the editor shows that the first start is adjusted to (\\d{2}:\\d{2}) in (.+)") {
            node("event-start-adjustment").assertTextContains("Start adjusted to ${it.groupValues[1]} in ${it.groupValues[2]}", substring = true)
        }
        step("Then the requested recurrence clock remains (\\d{2}:\\d{2})") {
            node("event-hour").assertTextEquals(it.groupValues[1])
            node("event-start-adjustment").assertTextContains("recurrence clock remains ${it.groupValues[1]}", substring = true)
        }
        step("When the owner saves Course") { press("event-save"); node("event-editor").assertDoesNotExist() }
        step("Then the computed interval is (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) to (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) in Europe/Paris") {
            assertEquals("Europe/Paris", environment.clock.zone.id)
            ensureTimedDetails(it.groupValues[1], it.groupValues[2])
            assertTimedDetails(it.groupValues[1], it.groupValues[2], it.groupValues[3], it.groupValues[4])
        }
        step("Then the next occurrence is (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) to (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) in Europe/Paris") {
            assertEquals("Europe/Paris", environment.clock.zone.id)
            openTimedAt(it.groupValues[1], "Course", it.groupValues[2])
            assertTimedDetails(it.groupValues[1], it.groupValues[2], it.groupValues[3], it.groupValues[4])
        }
        step("Then Course starts at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) and at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2})") {
            assertDisplayedTimed(it.groupValues[2], "Course", it.groupValues[1])
            assertDisplayedTimed(it.groupValues[4], "Course", it.groupValues[3])
        }
        step("Then exactly (\\d+) Course starts exist from (\\d{4}-\\d{2}-\\d{2}) through (\\d{4}-\\d{2}-\\d{2})") {
            var day = LocalDate.parse(it.groupValues[2]); val end = LocalDate.parse(it.groupValues[3])
            var total = 0
            while (day <= end) {
                display("Day", day)
                total += ui.onAllNodesWithText("Course", substring = true, useUnmergedTree = true)
                    .fetchSemanticsNodes().size
                day = day.plusDays(1)
            }
            assertEquals(it.groupValues[1].toInt(), total)
        }
        step("When the owner creates Night with \\+ at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) without a description") {
            zoneNightHour = it.groupValues[1]
            zoneView = listOf("Month", "Week", "Day").single { view -> present("view-$view") }
            node("create-event").performClick()
            draft("Night", it.groupValues[2], "", zoneNightHour)
            press("event-save"); node("event-editor").assertDoesNotExist()
        }
        step("Then exactly (\\d+) Night start exists on (\\d{4}-\\d{2}-\\d{2})") {
            display("Day", LocalDate.parse(it.groupValues[2]))
            assertEquals(it.groupValues[1].toInt(), ui.onAllNodesWithText("${zoneNightHour}  Night", substring = true,
                useUnmergedTree = true).fetchSemanticsNodes().size)
        }
        step("Then no second Night start exists at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) in UTC") {
            assertEquals("UTC", environment.clock.zone.id)
            if (present("event-details")) press("details-back")
            display("Day", LocalDate.parse(it.groupValues[2]))
            assertEquals(0, ui.onAllNodesWithText("${it.groupValues[1]}  Night", substring = true,
                useUnmergedTree = true).fetchSemanticsNodes().size)
            assertEquals(1, ui.onAllNodesWithText("00:30  Night", substring = true,
                useUnmergedTree = true).fetchSemanticsNodes().size)
        }
        step("Given the owner opened event creation with \\+ for Night on (\\d{4}-\\d{2}-\\d{2})") {
            display("Day", LocalDate.parse(it.groupValues[1])); node("create-event").performClick()
            fill("event-title", "Night")
        }
        step("When the owner chooses start (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) and end (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) in Europe/Paris") {
            assertEquals("Europe/Paris", environment.clock.zone.id)
            zoneNightHour = it.groupValues[2]
            fill("event-date", it.groupValues[1]); fill("event-hour", zoneNightHour)
            fill("event-end-date", it.groupValues[3]); fill("event-end-hour", it.groupValues[4])
        }
        step("Then the editor identifies the chosen end as (.+)") {
            val expected = it.groupValues[1]
            if (expected.contains("spring gap")) {
                node("event-end-adjustment").assertTextContains("${Regex("\\d{2}:\\d{2}").find(expected)?.value} after the spring gap", substring = true)
            } else {
                assertTrue(expected.contains("second 02:30") && expected.contains("first 02:30"))
                node("event-end-adjustment").assertTextContains("second 02:30 after the first 02:30", substring = true)
            }
        }
        step("When the owner saves Night") { press("event-save"); node("event-editor").assertDoesNotExist() }
        step("Then Night is listed once on (\\d{4}-\\d{2}-\\d{2}) in Europe/Paris") {
            assertEquals("Europe/Paris", environment.clock.zone.id)
            assertDisplayedTimed(it.groupValues[1], "Night", zoneNightHour)
        }
        step("Then exactly one Night event exists") {
            if (present("event-details")) press("details-back")
            val day = if (zoneNightHour == "02:30") "2026-10-25" else "2027-03-28"
            display("Day", LocalDate.parse(day))
            assertEquals(1, ui.onAllNodesWithText("00:30  Night", substring = true,
                useUnmergedTree = true).fetchSemanticsNodes().size)
        }
        step("When the owner creates Course in Europe/Paris starting (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) ending (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) every (\\d+) weeks without an ending choice") {
            assertEquals("Europe/Paris", environment.clock.zone.id)
            node("create-event").performClick()
            draft("Course", it.groupValues[1], "", it.groupValues[2])
            fill("event-end-date", it.groupValues[3]); fill("event-end-hour", it.groupValues[4])
            press("event-repeat-row"); chooseRepeat("weeks", it.groupValues[5].toInt())
            press("event-save"); node("event-editor").assertDoesNotExist()
            zoneDurations.clear()
        }
        step("Then the (first|second|third|fourth) occurrence (?:is|continues on) (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) to (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) in Europe/Paris") {
            assertEquals("Europe/Paris", environment.clock.zone.id)
            assertEquals(listOf("first", "second", "third", "fourth").indexOf(it.groupValues[1]), zoneDurations.size)
            openTimedAt(it.groupValues[2], "Course", it.groupValues[3])
            assertTimedDetails(it.groupValues[2], it.groupValues[3], it.groupValues[4], it.groupValues[5])
            zoneDurations += detailsDurationMinutes()
            press("details-back")
        }
        step("Then each of those four occurrences lasts (\\d+) elapsed minutes") {
            assertEquals(4, zoneDurations.size)
            assertTrue(zoneDurations.all { duration -> duration == it.groupValues[1].toLong() })
        }
        step("When the owner chooses start (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) and end (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2}) in Europe/Paris and attempts to save") {
            assertEquals("Europe/Paris", environment.clock.zone.id)
            fill("event-date", it.groupValues[1]); fill("event-hour", it.groupValues[2])
            fill("event-end-date", it.groupValues[3]); fill("event-end-hour", it.groupValues[4])
            press("event-save"); node("event-editor").assertExists()
        }
        step("Then Night is not saved") {
            press("event-close")
            display("Day", LocalDate.parse("2026-10-25"))
            assertFalse(label("Night"))
        }
        step("Then Night is represented on (\\d{4}-\\d{2}-\\d{2})") {
            if (present("event-details")) press("details-back")
            display(zoneView, LocalDate.parse(it.groupValues[1]))
            if (zoneView == "Month") assertTrue(monthTitles(it.groupValues[1]).contains("Night"))
            else assertTrue(label("Night"))
        }
        step("Then its representation on (\\d{4}-\\d{2}-\\d{2}) is (present|absent)") {
            display("Day", LocalDate.parse(it.groupValues[1]))
            assertEquals(it.groupValues[2] == "present", label("Night"))
        }
        step("Then opening any visible fragment identifies the same start (\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2})") {
            if (!label("Night")) display("Day", LocalDate.parse(it.groupValues[1]))
            openEvent("Night")
            node("details-date").assertTextContains(eventDateLabel(it.groupValues[1], environment.locale, false), substring = true)
            val rendered = node("details-time").fetchSemanticsNode()
                .config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("")
            assertTrue("Different fragment/start: $rendered", rendered.startsWith(it.groupValues[2]))
        }
        step("When the owner deletes Night once from its starting date and confirms") {
            if (present("event-details")) press("details-back")
            display("Day", LocalDate.parse("2027-01-15")); openEvent("Night")
            node("details-delete").performClick(); node("details-delete-confirm").performClick()
            node("event-details").assertDoesNotExist()
        }
        step("Then Night is absent from both (\\d{4}-\\d{2}-\\d{2}) and (\\d{4}-\\d{2}-\\d{2})") {
            for (date in it.groupValues.drop(1)) { display("Day", LocalDate.parse(date)); assertFalse(label("Night")) }
        }
    }
}
