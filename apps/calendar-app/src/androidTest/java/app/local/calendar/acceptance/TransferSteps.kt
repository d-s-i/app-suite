package app.local.calendar.acceptance

import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import app.local.calendar.*
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.Locale
import java.util.UUID
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Actual Compose transfer flow with the Android document picker boundary replaced by local files. */
abstract class TransferSteps {
    @get:Rule val ui = createEmptyComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefix = "transfer-${UUID.randomUUID()}"
    private val fixtureNames = listOf("$prefix-source.db", "$prefix-destination.db")
    private val directory by lazy { File(context.cacheDir, prefix).apply { mkdir() } }
    private val export by lazy { Document(File(directory, "export")) }
    private val recovery by lazy { Document(File(directory, "recovery")) }
    private val secondRecovery by lazy { Document(File(directory, "recovery2")) }
    private var selected: CalendarDocument? = null
    private val picker = object : CalendarDocumentPicker {
        override fun open(result: (CalendarDocument?) -> Unit) { result(selected) }
        override fun create(name: String, result: (CalendarDocument?) -> Unit) { result(selected) }
    }
    private data class Document(val file: File) : CalendarDocument {
        override fun input() = file.inputStream()
        override fun output() = file.outputStream()
    }
    private var activity: ActivityScenario<MainActivity>? = null
    private lateinit var store: LocalEvents
    private lateinit var date: LocalDate
    private lateinit var original: CalendarEvent
    private lateinit var imported: CalendarEvent
    private lateinit var series: CalendarEvent
    private var time = LocalTime.of(9, 0)

    private fun open(index: Int) {
        activity?.close()
        if (::store.isInitialized) store.close()
        val environment = CalendarEnvironment(Clock.fixed(date.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC), Locale.US, true)
        store = LocalEvents(context, fixtureNames[index])
        activity = ActivityScenario.launch(MainActivity::class.java)
        activity!!.onActivity { it.setContent { CalendarApp(environment, store, picker) } }
        node("view-Month").assertExists()
    }
    private fun node(tag: String) = ui.onNodeWithTag(tag, useUnmergedTree = true)
    private fun click(tag: String) = node(tag).performClick()
    private fun message(text: String) {
        ui.waitUntil(8_000) { ui.onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    }
    private fun choose(tag: String, document: CalendarDocument?) {
        selected = document; click("open-drawer"); click(tag)
    }
    private fun chooseImport(document: CalendarDocument?) = choose("transfer-import", document)
    private fun commit(copy: Document) {
        message("Import will replace all existing Calendar data, not merge it")
        node("transfer-replace").assertDoesNotExist()
        selected = copy; click("transfer-recovery")
        message("Recovery copy saved")
        click("transfer-replace"); message("Calendar data imported"); click("transfer-dismiss")
    }
    private fun details(on: LocalDate, label: String) {
        if (ui.onAllNodesWithTag("view-Day", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) {
            click("open-drawer"); click("choose-Month")
        }
        node("date-$on").performSemanticsAction(SemanticsActions.OnClick)
        node("day-header-$on").assertExists()
        ui.onNodeWithText(label, useUnmergedTree = true).performScrollTo().performClick()
    }
    private fun originalVisible() {
        if (ui.onAllNodesWithTag("transfer-dismiss", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) click("transfer-dismiss")
        details(date, "All day  ${original.title}")
        node("details-title").assertTextEquals(original.title)
        node("details-description").assertTextEquals(original.description)
        click("details-back")
        assertEquals(listOf(original), store.all())
    }
    private fun writeFixture(event: CalendarEvent) { export.output().use { CalendarBackup.write(it, listOf(event)) } }

    @Test fun rejectsWellFormedBackupWithInvalidTimedRecord() {
        date = LocalDate.of(2028, 2, 15)
        open(0)
        try {
            val existing = CalendarEvent(title = "Existing", description = "Original details", date = date)
            original = existing.copy(id = store.save(existing))
            open(0)
            val valid = CalendarEvent(id = 44, title = "Valid first record", date = date)
            val invalid = CalendarEvent(id = 45, title = "Invalid second record", date = date,
                time = LocalTime.NOON, elapsedMinutes = Long.MAX_VALUE)
            export.output().use { CalendarBackup.write(it, listOf(valid, invalid)) }
            chooseImport(export)
            message("This file cannot be imported")
            node("transfer-recovery").assertDoesNotExist()
            node("transfer-replace").assertDoesNotExist()
            originalVisible()
        } finally { closeFixture() }
    }

    private fun closeFixture() {
        activity?.close(); store.close(); fixtureNames.forEach(context::deleteDatabase); directory.deleteRecursively()
    }

    fun runScenario(id: String, steps: List<Pair<String, String>>) {
        val iso = "\\d{4}-\\d{2}-\\d{2}"
        val hour = "\\d{2}:\\d{2}"
        date = steps.firstNotNullOfOrNull { Regex(iso).find(it.second)?.value }?.let(LocalDate::parse) ?: LocalDate.of(2028, 2, 15)
        open(0)
        val actions = mutableListOf<Pair<Regex, (MatchResult) -> Unit>>()
        fun step(pattern: String, action: (MatchResult) -> Unit) { actions += Regex(pattern) to action }
        step("Given Calendar contains a timed event named (.+) with description (.+) on ($iso) at ($hour)") {
            time = LocalTime.parse(it.groupValues[4])
            val event = CalendarEvent(title = it.groupValues[1], description = it.groupValues[2], date = LocalDate.parse(it.groupValues[3]), time = time)
            original = event.copy(id = store.save(event))
        }
        step("Given Calendar contains an all-day series named (.+) with a changed occurrence named (.+) on ($iso)") {
            val event = CalendarEvent(title = it.groupValues[1], date = date, recurrence = RecurrenceRule(RecurrenceUnit.Days, 1))
            val eventId = store.save(event)
            val exception = LocalDate.parse(it.groupValues[3])
            val occurrence = event.copy(id = eventId).inheritedOccurrence(exception)!!
            assertTrue(store.editOccurrence(eventId, exception, occurrence.copy(title = it.groupValues[2])))
            series = store.all().single { row -> row.id == eventId }
        }
        step("When the owner exports Calendar data to a chosen local file") {
            choose("transfer-export", export); message("Calendar data exported"); click("transfer-dismiss")
        }
        step("When the owner imports that file into an empty Calendar installation on another dedicated device") {
            // Development isolation: two app-private databases, one dedicated emulator. Physical-device transfer is external QA.
            open(1); assertTrue(store.all().isEmpty()); chooseImport(export); commit(recovery)
        }
        step("Then (.+) appears with description (.+) at ($hour) on ($iso)") {
            details(LocalDate.parse(it.groupValues[4]), "${it.groupValues[3]}  ${it.groupValues[1]}")
            node("details-description").assertTextEquals(it.groupValues[2]); click("details-back")
        }
        step("Then (.+) and (.+) retain their dates and recurrence settings") {
            val exception = series.occurrenceEdits.keys.single()
            for ((on, name) in listOf(series.date to it.groupValues[1], exception to it.groupValues[2])) {
                details(on, "All day  $name"); node("details-recurrence").assertTextEquals("Every day"); click("details-back")
            }
            assertEquals(listOf(series, original).sortedBy { row -> row.time }, store.all())
        }
        step("Then no Google account or automatic synchronization was required") {
            val settings = context.contentResolver
            assertEquals(1, Settings.Global.getInt(settings, Settings.Global.AIRPLANE_MODE_ON, -1))
            assertEquals(0, Settings.Global.getInt(settings, Settings.Global.WIFI_ON, -1))
            node("calendar-app").assertExists()
        }
        step("Given the app contains an event named (.+)") {
            val event = CalendarEvent(title = it.groupValues[1], description = "Original details", date = date)
            original = event.copy(id = store.save(event))
            open(0)
        }
        step("Given the owner has a valid local export containing an event named (.+) but not (.+)") {
            assertNotEquals(it.groupValues[2], it.groupValues[1]); assertEquals(original.title, it.groupValues[2])
            imported = CalendarEvent(id = 44, title = it.groupValues[1], date = date)
            writeFixture(imported)
        }
        step("When the owner chooses that file for import") { chooseImport(export) }
        step("Then the app offers a recovery copy of (.+) before replacing any data") {
            message("Save a recovery copy"); node("transfer-recovery").assertExists()
            assertEquals(it.groupValues[1], store.all().single().title)
            selected = null; click("transfer-recovery")
            node("transfer-replace").assertDoesNotExist(); assertEquals(listOf(original), store.all())
        }
        step("Then the app warns that importing will replace (.+) rather than merge it") {
            message("Import will replace all existing Calendar data, not merge it")
            assertEquals(it.groupValues[1], store.all().single().title)
        }
        step("When the owner confirms replacement after preserving the recovery copy") { commit(recovery) }
        step("Then (.+) appears exactly once") {
            ui.onAllNodesWithText(it.groupValues[1], useUnmergedTree = true).assertCountEquals(1)
            assertEquals(listOf(imported), store.all())
        }
        step("Then (.+) is absent from the calendar") {
            ui.onAllNodesWithText(it.groupValues[1], useUnmergedTree = true).assertCountEquals(0)
        }
        step("Then the recovery copy can restore (.+) through the normal import action") {
            chooseImport(recovery); commit(secondRecovery)
            assertEquals(original.title, it.groupValues[1]); originalVisible()
        }
        step("When the owner chooses that file for import but cancels replacement") {
            chooseImport(export); message("Save a recovery copy"); click("transfer-cancel")
        }
        step("Then (.+) remains available with its original details") {
            assertEquals(original.title, it.groupValues[1]); originalVisible()
        }
        step("Then (.+) does not appear") { ui.onAllNodesWithText("All day  ${it.groupValues[1]}", useUnmergedTree = true).assertCountEquals(0) }
        step("When the owner chooses (a plain text file that is not a Calendar export|a truncated Calendar export) for import") {
            if (it.groupValues[1].startsWith("a plain text")) export.file.writeText("Not Calendar data")
            else {
                writeFixture(CalendarEvent(id = 44, title = "Partial", date = date))
                val bytes = export.file.readBytes(); export.file.writeBytes(bytes.copyOf(bytes.size - 1))
            }
            chooseImport(export)
        }
        step("Then the app reports that the file cannot be imported") {
            message("This file cannot be imported"); node("transfer-replace").assertDoesNotExist()
        }
        step("Then no partially imported events appear") {
            assertEquals(listOf(original), store.all())
            ui.onAllNodesWithText("All day  Partial", useUnmergedTree = true).assertCountEquals(0)
        }
        try {
            var phase = "Given"
            for ((keyword, text) in steps) {
                if (keyword != "And") phase = keyword
                val label = "$phase $text"
                val (pattern, action) = actions.singleOrNull { it.first.matches(label) } ?: error("$id: unmatched or ambiguous $label")
                try { action(requireNotNull(pattern.matchEntire(label))) }
                catch (error: Throwable) { throw AssertionError("$id: $label", error) }
            }
        } finally { closeFixture() }
    }
}
