package app.local.calendar.acceptance

import android.database.sqlite.SQLiteFullException
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import app.local.calendar.*
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import java.util.UUID
import org.junit.Assert.*
import org.junit.Rule

/** Development fault injection only; this does not impose a storage failure on the device. */
open class FailureSteps {
    @get:Rule val ui = createEmptyComposeRule()
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val database = "failure-${UUID.randomUUID()}.db"
    private val date = LocalDate.of(2028, 2, 15)
    private var activity: ActivityScenario<MainActivity>? = null
    private lateinit var original: CalendarEvent
    private val unreadable = "This is not a SQLite database".repeat(64).toByteArray()
    private lateinit var sqlite: LocalEvents
    private lateinit var fault: FaultStore

    private class FaultStore(private val real: CalendarEventStore) : CalendarEventStore by real {
        @Volatile var failSave = false
        @Volatile var failDelete = false
        override fun save(event: CalendarEvent): Long = real.save(event).also {
            // Fail after the SQLite write, while the caller still owns its transaction.
            if (failSave) throw SQLiteFullException("Fixture write failed")
        }
        override fun delete(id: Long): Boolean {
            if (failDelete) throw SQLiteFullException("Fixture delete failed")
            return real.delete(id)
        }
    }

    private fun open() {
        val environment = CalendarEnvironment(Clock.fixed(date.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC), Locale.US, true)
        activity = ActivityScenario.launch(MainActivity::class.java)
        activity!!.onActivity { it.setContent { CalendarApp(environment, sqlite, null, fault) } }
        node("calendar-app").assertExists()
    }

    private fun node(tag: String) = ui.onNodeWithTag(tag, useUnmergedTree = true)
    private fun click(tag: String) { node(tag).performClick() }
    private fun openOriginal(title: String) {
        node("date-$date").performSemanticsAction(SemanticsActions.OnClick)
        ui.onNodeWithText("All day  $title", useUnmergedTree = true).performScrollTo().performClick()
        node("details-title").assertTextEquals(title)
    }

    fun runScenario(id: String, steps: List<Pair<String, String>>) {
        sqlite = LocalEvents(context, database)
        fault = FaultStore(SqliteCalendarEventStore(sqlite))
        val file = context.getDatabasePath(database)
        val actions = mutableListOf<Pair<Regex, (MatchResult) -> Unit>>()
        fun step(pattern: String, run: (MatchResult) -> Unit) { actions += Regex(pattern) to run }
        fun save() { node("event-save").performScrollTo().performClick() }
        fun assertSaved(description: String) {
            assertEquals(listOf(original.copy(description = description)), sqlite.all())
        }
        step("Given the app contains an event named (.+?)(?: with description (.+))?") {
            val event = CalendarEvent(title = it.groupValues[1], description = it.groupValues[2].ifEmpty { "Original details" }, date = date)
            original = event.copy(id = sqlite.save(event)); open()
        }
        step("Given the dedicated device cannot complete a local (save|deletion)") {
            if (it.groupValues[1] == "save") fault.failSave = true else fault.failDelete = true
        }
        step("When the owner changes (.+) description to (.+) and taps Save") {
            openOriginal(it.groupValues[1]); click("details-edit")
            node("event-description").performScrollTo().performTextReplacement(it.groupValues[2]); save()
        }
        step("Then the app reports that the save failed") { node("event-error").assertTextEquals("Could not save event. Please retry.") }
        step("Then the unsaved description (.+) (?:remains|is still) available for retry") {
            node("event-description").assertTextContains(it.groupValues[1])
        }
        step("Then the saved description (.+) remains unchanged") { assertSaved(it.groupValues[1]) }
        step("Then the saved description remains (.+)") { assertSaved(it.groupValues[1]) }
        step("When the device can save again and the owner retries Save") { fault.failSave = false; save(); node("event-editor").assertDoesNotExist() }
        step("Then (.+) has saved description (.+)") {
            assertEquals(it.groupValues[1], original.title); assertSaved(it.groupValues[2])
            ui.onNodeWithText("All day  ${it.groupValues[1]}", useUnmergedTree = true).performScrollTo().performClick()
            node("details-description").assertTextEquals(it.groupValues[2])
        }
        step("When the owner presses system Back") {
            // Text injection can leave the soft keyboard open. Close it in the fixture
            // so the single system Back below is delivered to the editor, not the IME.
            var focused = false
            var imeVisible: Boolean? = null
            var hideRequested = false
            try {
                ui.waitUntil(5_000) {
                    activity!!.onActivity {
                        val decor = it.window.decorView
                        focused = decor.hasWindowFocus()
                        imeVisible = ViewCompat.getRootWindowInsets(decor)?.isVisible(WindowInsetsCompat.Type.ime())
                        if (focused && imeVisible == true && !hideRequested) {
                            WindowCompat.getInsetsController(it.window, decor).hide(WindowInsetsCompat.Type.ime())
                            hideRequested = true
                        }
                    }
                    focused && imeVisible == false
                }
            } catch (e: ComposeTimeoutException) {
                throw AssertionError("Back not sent: windowFocused=$focused, imeVisible=$imeVisible, hideRequested=$hideRequested", e)
            }
            // Root insets report the IME hidden before its input routing has settled.
            // Wait before injecting one Back key pair; otherwise its down event can reach the IME.
            android.os.SystemClock.sleep(350)
            android.os.ParcelFileDescriptor.AutoCloseInputStream(
                instrumentation.uiAutomation.executeShellCommand("input keyevent KEYCODE_BACK"),
            ).use { it.readBytes() }
            ui.waitUntil(5_000) { ui.onAllNodesWithTag("unsaved-event-warning", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        }
        step("Then the app warns that (.+) was not saved") {
            node("unsaved-event-warning").assertExists()
            node("event-description").assertTextContains(it.groupValues[1])
        }
        step("When the owner chooses to continue editing") { click("unsaved-event-continue"); node("unsaved-event-warning").assertDoesNotExist() }
        step("When the owner requests deletion of (.+) and confirms") {
            openOriginal(it.groupValues[1]); click("details-delete"); click("details-delete-confirm")
        }
        step("Then the app reports that deletion failed") { node("details-delete-error").assertTextEquals("Could not delete event. Please retry.") }
        step("Then (.+) remains available with its original details") {
            node("details-title").assertTextEquals(it.groupValues[1]); node("details-description").assertTextEquals(original.description)
            assertSaved(original.description)
        }
        step("When the device can save again and the owner retries deletion") { fault.failDelete = false; click("details-delete-confirm") }
        step("Then (.+) is absent from the calendar") {
            node("event-details").assertDoesNotExist()
            ui.onAllNodesWithText("All day  ${it.groupValues[1]}", useUnmergedTree = true).assertCountEquals(0)
            assertTrue(sqlite.all().isEmpty())
        }
        step("Given the dedicated device contains Calendar data the installed app cannot read") { file.parentFile?.mkdirs(); file.writeBytes(unreadable) }
        step("When the owner opens Calendar") { open() }
        step("Then the app reports that saved data cannot be read") {
            node("storage-error").assertTextContains("Calendar data could not be read", substring = true)
        }
        step("Then the app does not represent the unreadable data as an empty calendar ready to replace") {
            node("month-grid").assertDoesNotExist(); node("create-event").assertDoesNotExist()
            node("event-editor").assertDoesNotExist()
        }
        step("Then the app does not automatically erase or replace the unreadable data") { assertArrayEquals(unreadable, file.readBytes()) }
        try {
            var phase = "Given"
            for ((keyword, text) in steps) {
                if (keyword != "And") phase = keyword
                val label = "$phase $text"
                val (pattern, run) = actions.singleOrNull { it.first.matches(label) } ?: error("$id: unmatched or ambiguous $label")
                try { run(requireNotNull(pattern.matchEntire(label))) }
                catch (e: Throwable) { throw AssertionError("$id: $label", e) }
            }
        } finally { activity?.close(); sqlite.close(); context.deleteDatabase(database) }
    }
}
