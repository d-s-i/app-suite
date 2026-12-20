package app.local.calendar.acceptance

import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import app.local.calendar.CalendarApp
import app.local.calendar.CalendarDocument
import app.local.calendar.CalendarDocumentPicker
import app.local.calendar.ReminderDelay
import java.io.File
import app.local.calendar.CalendarEnvironment
import app.local.calendar.LocalEvents
import app.local.calendar.MainActivity
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.Locale
import java.util.UUID
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule

/** Same generated JUnit/Compose pipeline; the SQLite fixture outlives each activity. */
open class PersistenceSteps {
    @get:Rule val ui = createEmptyComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = "persistence-acceptance-${UUID.randomUUID()}.db"
    private var activity: ActivityScenario<MainActivity>? = null
    private var store: LocalEvents? = null
    private lateinit var date: String
    private lateinit var title: String
    private lateinit var hour: String

    private var databaseName = database
    private val files by lazy { File(context.cacheDir, database).apply { mkdir() } }
    private var document: CalendarDocument? = null
    private val picker = object : CalendarDocumentPicker {
        override fun open(result: (CalendarDocument?) -> Unit) = result(document)
        override fun create(name: String, result: (CalendarDocument?) -> Unit) = result(document)
    }

    private fun selectFile(name: String) {
        val file = File(files, name)
        document = object : CalendarDocument {
            override fun input() = file.inputStream()
            override fun output() = file.outputStream()
        }
    }

    private fun open() {
        val local = LocalEvents(context, databaseName).also { store = it }
        val instant = LocalDate.parse(date).atTime(12, 0).toInstant(ZoneOffset.UTC)
        val environment = CalendarEnvironment(Clock.fixed(instant, ZoneOffset.UTC), Locale.US, true)
        activity = ActivityScenario.launch(MainActivity::class.java)
        activity!!.onActivity { it.setContent { CalendarApp(environment, local, picker) } }
        node("view-Month").assertExists()
    }

    private fun close() {
        activity?.close()
        activity = null
        store?.close()
        store = null
    }

    private fun offline() {
        val settings = context.contentResolver
        assertEquals("Airplane mode must be on", 1, Settings.Global.getInt(settings, Settings.Global.AIRPLANE_MODE_ON, -1))
        assertEquals("Wi-Fi must be off", 0, Settings.Global.getInt(settings, Settings.Global.WIFI_ON, -1))
        // Shell package visibility lets this check detect Play services even when the app cannot query them.
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val packages = android.os.ParcelFileDescriptor.AutoCloseInputStream(
            automation.executeShellCommand("pm list packages com.google.android.gms")
        ).bufferedReader().use { it.readText().lineSequence().toList() }
        assertFalse("Dedicated AOSP fixture must not have Play services", "package:com.google.android.gms" in packages)
    }

    private fun node(tag: String) = ui.onNodeWithTag(tag, useUnmergedTree = true)
    private fun fill(tag: String, text: String) = node(tag).performScrollTo().performTextReplacement(text)
    private fun click(tag: String) { node(tag).performClick() }

    private fun create(name: String, time: String?, description: String = "") {
        click("create-event")
        fill("event-title", name)
        if (time == null) click("event-all-day-switch") else fill("event-hour", time)
        if (description.isNotEmpty()) fill("event-description", description)
        node("event-save").performScrollTo().performClick()
        node("event-editor").assertDoesNotExist()
    }

    private fun day(value: String) {
        node("date-$value").performSemanticsAction(SemanticsActions.OnClick)
        node("day-header-$value").assertExists()
    }

    private fun event(label: String) = ui.onNodeWithText(label, useUnmergedTree = true)
    private fun details(label: String) {
        event(label).performScrollTo().performClick()
        node("event-details").assertExists()
    }

    fun runScenario(id: String, steps: List<Pair<String, String>>) {
        when (id) {
            "PERSISTENCE-001-S02" -> assumeTrue("NOT_RUN: a device reboot terminates AndroidJUnitRunner", false)
            "PERSISTENCE-001-S03" -> assumeTrue("NOT_RUN in AndroidJUnitRunner: APK replacement requires the separate S03 fixture", false)
        }
        check(id in setOf("PERSISTENCE-001-S01", "PERSISTENCE-001-S04", "PERSISTENCE-001-S13")) { "Unexpected scenario $id" }
        val iso = "\\d{4}-\\d{2}-\\d{2}"
        val clock = "\\d{2}:\\d{2}"
        date = if (id == "PERSISTENCE-001-S13") "2028-02-15" else steps.firstNotNullOf { Regex(iso).find(it.second)?.value }
        val actions = mutableListOf<Pair<Regex, (MatchResult) -> Unit>>()
        fun step(pattern: String, action: (MatchResult) -> Unit) { actions += Regex(pattern) to action }
        step("Given the app contains no events on the dedicated test device") {
            assertTrue(store!!.all().isEmpty())
        }
        step("Given the device is offline and has no Google Play services") { offline() }
        step("When the owner creates a timed event named (.+) on ($iso) at ($clock) with description (.+)") {
            val (_, name, whenDate, time, desc) = it.groupValues
            assertEquals(date, whenDate)
            create(name, time, desc)
        }
        step("When the owner closes the app and launches it again") { close(); open() }
        step("Then (.+) appears on ($iso) at ($clock)") {
            title = it.groupValues[1]; hour = it.groupValues[3]
            day(it.groupValues[2])
            ui.onAllNodesWithText("$hour  $title", useUnmergedTree = true).assertCountEquals(1)
        }
        step("Then its details show description (.+) and an automatic one-hour interval") {
            details("$hour  $title")
            node("details-title").assertTextEquals(title)
            node("details-description").assertTextEquals(it.groupValues[1])
            node("details-time").assertTextEquals("$hour – ${LocalTime.parse(hour).plusHours(1)}")
        }
        step("Then no sign-in or network connection was required") { offline(); node("event-details").assertExists() }
        step("Given the owner saved events named (.+) and (.+) on ($iso)") {
            assertEquals(date, it.groupValues[3])
            create(it.groupValues[1], null); create(it.groupValues[2], null)
        }
        step("When the owner changes (.+) description to (.+) and deletes (.+)") {
            day(date)
            details("All day  ${it.groupValues[1]}")
            click("details-edit"); fill("event-description", it.groupValues[2]); node("event-save").performScrollTo().performClick()
            node("event-editor").assertDoesNotExist()
            details("All day  ${it.groupValues[3]}")
            click("details-delete"); click("details-delete-confirm")
            node("event-details").assertDoesNotExist()
        }
        step("Then (.+) still has description (.+) on ($iso)") {
            day(it.groupValues[3]); details("All day  ${it.groupValues[1]}")
            node("details-description").assertTextEquals(it.groupValues[2]); click("details-back")
        }
        step("Then (.+) is still absent on ($iso)") {
            node("day-header-${it.groupValues[2]}").assertExists()
            ui.onAllNodesWithText("  ${it.groupValues[1]}", substring = true, useUnmergedTree = true)
                .assertCountEquals(0)
        }
        step("Given the owner saved an event named (.+) with reminders (one hour) and (one day) before") {
            click("create-event")
            fill("event-title", it.groupValues[1]); fill("event-hour", "15:00")
            node("event-reminders").performScrollTo().performClick()
            for (choice in reminderChoices(it)) click("reminder-${choice.name}")
            click("reminder-done")
            node("event-save").performScrollTo().performClick()
            node("event-editor").assertDoesNotExist()
        }
        step("When the owner closes the app and launches it again offline") { offline(); close(); open() }
        step("Then (.+) still has reminders (one hour) and (one day) before") {
            day(date); details("15:00  ${it.groupValues[1]}"); click("details-edit")
            node("event-reminders").performScrollTo().performClick()
            val expected = reminderChoices(it)
            for (choice in ReminderDelay.entries) {
                val row = node("reminder-${choice.name}")
                if (choice in expected) row.assertIsOn() else row.assertIsOff()
            }
        }
        step("When the owner exports Calendar data and imports it into an empty Calendar installation") {
            click("reminder-done"); click("event-cancel")
            node("event-editor").assertDoesNotExist()
            node("event-details").assertDoesNotExist()
            selectFile("export.calbackup"); click("open-drawer"); click("transfer-export")
            waitForMessage("Calendar data exported"); click("transfer-dismiss")
            close(); databaseName = "$database-import"; open(); assertTrue(store!!.all().isEmpty())
            click("open-drawer"); click("transfer-import")
            waitForMessage("Import will replace all existing Calendar data, not merge it")
            selectFile("recovery.calbackup"); click("transfer-recovery"); waitForMessage("Recovery copy saved")
            click("transfer-replace"); waitForMessage("Calendar data imported"); click("transfer-dismiss")
        }
        try {
            open()
            var phase = "Given"
            for ((keyword, text) in steps) {
                if (keyword != "And") phase = keyword
                val label = "$phase $text"
                val (pattern, action) = actions.singleOrNull { (pattern, _) -> pattern.matches(label) }
                    ?: error("$id: expected exactly one matching handler for $label")
                try { action(requireNotNull(pattern.matchEntire(label))) }
                catch (error: Throwable) { throw AssertionError("$id: $label", error) }
            }
        } finally {
            close()
            context.deleteDatabase(database)
            if (databaseName != database) context.deleteDatabase(databaseName)
            if (id == "PERSISTENCE-001-S13") files.deleteRecursively()
        }
    }

    private fun reminderChoices(match: MatchResult) = match.groupValues.drop(2).map {
        when (it) {
            "one hour" -> ReminderDelay.OneHour
            "one day" -> ReminderDelay.OneDay
            else -> error("Unknown reminder: $it")
        }
    }.toSet()

    private fun waitForMessage(text: String) = ui.waitUntil(8_000) {
        ui.onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }
}
