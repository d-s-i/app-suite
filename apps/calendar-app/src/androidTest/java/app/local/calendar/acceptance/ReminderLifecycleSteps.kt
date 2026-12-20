package app.local.calendar.acceptance

import android.app.Notification
import android.app.NotificationManager
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import app.local.calendar.*
import app.suite.design.SuiteTheme
import java.time.*
import java.time.temporal.ChronoUnit
import java.util.Locale
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule

/** Observes real Android notifications; the opt-in device-clock cases jump only between observation windows. */
abstract class ReminderLifecycleSteps {
    @get:Rule val ui = createEmptyComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val utc = ZoneOffset.UTC
    private val hour = "(\\d{2}:\\d{2})"
    private val date = "(\\d{4}-\\d{2}-\\d{2})"

    private fun shell(command: String) = ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
        .bufferedReader().use { it.readText().trim() }
    private fun node(tag: String) = ui.onNodeWithTag(tag, useUnmergedTree = true)
    private fun press(tag: String) = node(tag).performScrollTo().performClick()
    private fun fill(tag: String, text: String) = node(tag).performScrollTo().performTextReplacement(text)
    private fun match(pattern: String, step: String) = requireNotNull(Regex(pattern).matchEntire(step)) { "Unmatched step: $step" }.groupValues.drop(1)
    private fun instant(date: String, time: String) = LocalDateTime.parse("${date}T$time").toInstant(utc)
    private fun delay(label: String) = ReminderDelay.entries.single { it.label == label }

    fun runScenario(id: String, steps: List<Pair<String, String>>) {
        val pending = when (id) {
            "REMINDERS-001-S11" -> "needs a host-staged shutdown spanning the missed target; reboot stops instrumentation"
            "REMINDERS-001-S06", "REMINDERS-001-S07", "REMINDERS-001-S08", "REMINDERS-001-S09", "REMINDERS-001-S10" -> null
            else -> error("Unknown lifecycle scenario: $id")
        }
        assumeTrue("NOT_RUN: $pending", pending == null)
        assumeTrue("NOT_RUN: lifecycle fixture requires dedicated AOSP test AVD",
            shell("getprop ro.boot.qemu.avd_name") == "events-001-f07-test")
        val texts = steps.map { it.second }
        val deviceClock = InstrumentationRegistry.getArguments().getString("reminderDeviceClock") == "true"
        if (id == "REMINDERS-001-S08" && texts[1].startsWith("the owner moves")) {
            assumeTrue("NOT_RUN: enable reminderLongWindow or reminderDeviceClock on a disposable offline AVD",
                deviceClock || InstrumentationRegistry.getArguments().getString("reminderLongWindow") == "true")
        }
        assertEquals("1", shell("settings get global airplane_mode_on"))
        assertEquals("0", shell("settings get global wifi_on"))
        assertTrue(shell("pm list packages com.google.android.gms").isBlank())
        assertEquals("ACTIVE", shell("cmd deviceidle get deep"))
        val app = context.packageName
        shell("pm grant $app android.permission.POST_NOTIFICATIONS")
        shell("cmd appops set --uid $app SCHEDULE_EXACT_ALARM allow")
        assertEquals(ReminderAccess.Ready, AndroidReminders.access(context))
        val target = Instant.now().plusSeconds(45).truncatedTo(ChronoUnit.MINUTES).plusSeconds(60)
        LocalEvents(context).use { store ->
            when (id) {
                "REMINDERS-001-S06", "REMINDERS-001-S07", "REMINDERS-001-S09" -> {
                    assumeTrue("NOT_RUN: enable reminderDeviceClock on a disposable offline AVD",
                        deviceClock)
                    when (id) {
                        "REMINDERS-001-S06" -> springScenario(store, texts)
                        "REMINDERS-001-S07" -> zoneScenario(store, texts)
                        "REMINDERS-001-S09" -> occurrenceScenario(store, texts)
                    }
                }
                "REMINDERS-001-S08" -> editScenario(store, texts, target, deviceClock)
                "REMINDERS-001-S10" -> saveScenario(store, texts, target)
            }
        }
    }

    private fun launch(day: LocalDate): ActivityScenario<MainActivity> = ActivityScenario.launch(MainActivity::class.java).also { scenario ->
        val displayClock = Clock.fixed(day.atTime(8, 0).toInstant(utc), utc)
        scenario.onActivity { activity ->
            activity.setContent {
                SuiteTheme {
                    CompositionLocalProvider(LocalReminderAccess provides ReminderAccess.Ready) {
                        CalendarApp(CalendarEnvironment(displayClock, Locale.US, true))
                    }
                }
            }
        }
        node("view-Month").assertExists()
    }

    private fun openEvent(id: Long, day: LocalDate) {
        node("month-bar-$id-$day").performClick()
        node("event-details").assertExists()
    }

    private fun posted(title: String) = manager.activeNotifications.filter { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }
    private fun cleanup(store: LocalEvents, title: String, existing: Set<Long>) {
        posted(title).forEach { manager.cancel(it.tag, it.id) }
        store.all().filter { it.title == title && it.id !in existing }.forEach { store.delete(it.id) }
        AndroidReminders.refresh(context)
    }

    /** Sample the notification list and check the recorded post time over the full inclusive window. */
    private fun observe(title: String, start: Instant, end: Instant, expected: Boolean) {
        do {
            val items = posted(title)
            if (!expected || Instant.now() < start) assertTrue("Unexpected $title reminder: $items", items.isEmpty())
            assertTrue("Duplicate reminder for $title", items.size <= 1)
            if (items.isNotEmpty()) {
                assertEquals(start.toEpochMilli(), items.single().notification.`when`)
                assertTrue(items.single().postTime in start.toEpochMilli()..end.toEpochMilli())
            }
            SystemClock.sleep(120)
        } while (Instant.now() <= end)
        assertEquals(if (expected) 1 else 0, posted(title).size)
    }

    private fun clockBefore(window: Instant) {
        shell("settings put global auto_time 0")
        shell("cmd alarm set-time ${window.minusSeconds(20).toEpochMilli()}")
        assertTrue("Device clock did not enter the fixture window", Instant.now() in window.minusSeconds(20)..window.minusSeconds(10))
    }

    private fun zone(id: String): ZoneId {
        val expected = ZoneId.of(id)
        shell("settings put global auto_time_zone 0")
        shell("cmd alarm set-timezone $id")
        ui.waitUntil(5_000) { ZoneId.systemDefault().rules == expected.rules }
        return expected
    }

    private fun localInstant(day: String, time: String, zone: ZoneId) =
        LocalDateTime.parse("${day}T$time").atZone(zone).toInstant()

    private fun nextWindow(title: String, target: Instant, previousCount: Int) {
        assertEquals(previousCount, posted(title).size)
        posted(title).forEach { manager.cancel(it.tag, it.id) }
        clockBefore(target)
    }

    private fun springScenario(store: LocalEvents, steps: List<String>) {
        require(steps.size == 5)
        val (zoneId) = match("the phone zone is (\\S+) with reminder access granted", steps[0])
        val (title, day, start, origin, choice) = match("(.+) starts on $date at $hour in (\\S+) with a (.+) reminder", steps[1])
        val (targetDay, targetTime, targetZone) = match("the phone clock passes $date at $hour in (\\S+)", steps[2])
        val (oracleTitle, from, until, oracleZone, oracleDay) =
            match("exactly one reminder for (.+) arrives from $hour through $hour (\\S+) on $date inclusive, not before", steps[3])
        val (otherStart, otherEnd) = match("no second reminder arrives at the same local hour as the event, $hour, through $hour", steps[4])
        require(oracleTitle == title && targetDay == oracleDay && targetTime == from && otherStart == start)
        require(zoneId == origin && zoneId == targetZone && zoneId == oracleZone)
        val paris = zone(zoneId)
        val target = localInstant(targetDay, from, paris)
        clockBefore(target)
        val event = CalendarEvent(title = title, date = LocalDate.parse(day), time = LocalTime.parse(start), originZone = origin,
            reminders = setOf(delay(choice)))
        val existing = store.all().map { it.id }.toSet()
        assertTrue(posted(title).isEmpty())
        try {
            store.save(event)
            AndroidReminders.refresh(context)
            observe(title, target, localInstant(targetDay, until, paris), expected = true)
            val second = localInstant(targetDay, otherStart, paris)
            nextWindow(title, second, previousCount = 1)
            observe(title, second, localInstant(targetDay, otherEnd, paris), expected = false)
        } finally { cleanup(store, title, existing) }
    }

    private fun zoneScenario(store: LocalEvents, steps: List<String>) {
        require(steps.size == 5)
        val (title, day, last, choice) = match("(.+) is all-day from $date through $date with a (.+) reminder and reminder access granted", steps[0])
        val (before) = match("the phone zone is (\\S+)", steps[1])
        val (after) = match("the owner changes the phone zone to (\\S+) before either target time", steps[2])
        val (oracleTitle, oracleDay, from, until, oracleZone) =
            match("exactly one reminder for (.+) arrives on $date between $hour and $hour (\\S+) inclusive, not before", steps[3])
        require(title == oracleTitle && day == oracleDay && after == oracleZone)
        require(steps[4] == "no reminder arrives at the former $before target or for the second day of $title")
        val originalZone = zone(before)
        val newZone = ZoneId.of(after)
        val target = localInstant(day, from, newZone)
        val oldTarget = localInstant(day, from, originalZone)
        val secondDayTarget = localInstant(last, from, newZone)
        val duration = Duration.between(LocalTime.parse(from), LocalTime.parse(until))
        val existing = store.all().map { it.id }.toSet()
        assertTrue(posted(title).isEmpty())
        clockBefore(target)
        try {
            store.save(CalendarEvent(title = title, date = LocalDate.parse(day), endDate = LocalDate.parse(last), reminders = setOf(delay(choice))))
            AndroidReminders.refresh(context)
            ui.waitUntil(5_000) { scheduled(oldTarget) }
            shell("input keyevent KEYCODE_HOME")
            zone(after)
            ui.waitUntil(5_000) { scheduled(target) && !scheduled(oldTarget) && !scheduled(secondDayTarget) }
            observe(title, target, target.plus(duration), expected = true)
            nextWindow(title, oldTarget, previousCount = 1)
            observe(title, oldTarget, oldTarget.plus(duration), expected = false)
            nextWindow(title, secondDayTarget, previousCount = 0)
            observe(title, secondDayTarget, secondDayTarget.plus(duration), expected = false)
        } finally { cleanup(store, title, existing) }
    }

    private fun occurrenceScenario(store: LocalEvents, steps: List<String>) {
        require(steps.size == 6)
        val (title, start, day, choice) = match("(.+) starts at $hour UTC daily from $date with a (.+) reminder and reminder access granted", steps[0])
        val (movedDay, newStart, cancelledDay) =
            match("the owner moves only the $date occurrence to $hour UTC and cancels only the $date occurrence before their targets", steps[1])
        val absent = "no (.+) reminder arrives in the $hour to $hour UTC window on $date"
        val present = "exactly one (.+) reminder arrives between $hour and $hour UTC on $date, not before"
        val (oldTitle, oldFrom, oldUntil, oldDay) = match(absent, steps[2])
        val (newTitle, newFrom, newUntil, newDay) = match(present, steps[3])
        val (cancelledTitle, cancelledFrom, cancelledUntil, cancelledOracleDay) = match(absent, steps[4])
        val (nextTitle, nextFrom, nextUntil, nextDay) = match("$present that day's target", steps[5])
        require(listOf(oldTitle, newTitle, cancelledTitle, nextTitle).all { it == title })
        require(day == movedDay && movedDay == oldDay && oldDay == newDay && cancelledDay == cancelledOracleDay)
        val oldTarget = instant(oldDay, oldFrom)
        val movedTarget = instant(newDay, newFrom)
        val cancelledTarget = instant(cancelledDay, cancelledFrom)
        val nextTarget = instant(nextDay, nextFrom)
        val existing = store.all().map { it.id }.toSet()
        assertTrue(posted(title).isEmpty())
        zone("UTC")
        // Allow time for both Compose actions; no jump across the first observation window.
        val setup = oldTarget.minusSeconds(70)
        clockBefore(setup)
        val first = LocalDate.parse(day)
        try {
            val id = store.save(CalendarEvent(title = title, date = first, time = LocalTime.parse(start),
                reminders = setOf(delay(choice)), recurrence = RecurrenceRule(RecurrenceUnit.Days, 1)))
            launch(first).use {
                ui.waitUntil(5_000) { scheduled(oldTarget) && scheduled(cancelledTarget) && scheduled(nextTarget) }
                openEvent(id, LocalDate.parse(movedDay))
                node("details-edit").performClick(); node("details-edit-occurrence").performClick()
                fill("event-hour", newStart); press("event-save"); node("event-editor").assertDoesNotExist()
                node("view-Month").assertExists()
                openEvent(id, LocalDate.parse(cancelledDay))
                node("details-delete").performClick(); node("details-delete-occurrence").performClick()
                node("details-delete-confirm").performClick()
                ui.waitUntil(5_000) { !scheduled(oldTarget) && scheduled(movedTarget) && !scheduled(cancelledTarget) && scheduled(nextTarget) }
                assertTrue("Edits must finish before the first target", Instant.now() < oldTarget)
                shell("input keyevent KEYCODE_HOME")
                observe(title, oldTarget, instant(oldDay, oldUntil), expected = false)
                nextWindow(title, movedTarget, previousCount = 0)
                observe(title, movedTarget, instant(newDay, newUntil), expected = true)
                nextWindow(title, cancelledTarget, previousCount = 1)
                observe(title, cancelledTarget, instant(cancelledDay, cancelledUntil), expected = false)
                nextWindow(title, nextTarget, previousCount = 0)
                observe(title, nextTarget, instant(nextDay, nextUntil), expected = true)
            }
        } finally { cleanup(store, title, existing) }
    }

    private fun scheduled(target: Instant): Boolean =
        Regex("origWhen ${target.toEpochMilli()} whenElapsed \\d+ ${Regex.escape(context.packageName)}\\}")
            .containsMatchIn(shell("dumpsys alarm"))

    private fun editScenario(store: LocalEvents, steps: List<String>, target: Instant, deviceClock: Boolean) {
        require(steps.size == 4)
        val (title, start, day, choice) = match("(.+) starts at $hour UTC on $date with a (.+) reminder and reminder access granted", steps[0])
        val (oracleTitle, lower, upper, oracleDay) = match("no (.+) reminder arrives in the $hour to $hour UTC window on $date", steps[2])
        require(oracleTitle == title && oracleDay == day)
        val translation = Duration.between(instant(day, lower), target)
        val actualStart = instant(day, start).plus(translation).atOffset(utc)
        val oldEnd = instant(day, upper).plus(translation)
        val event = CalendarEvent(title = title, date = actualStart.toLocalDate(), time = actualStart.toLocalTime(), reminders = setOf(delay(choice)))
        val existing = store.all().map { it.id }.toSet()
        assertTrue(posted(title).isEmpty())
        val id = store.save(event)
        try {
            launch(event.date).use {
                // A missing notification must result from the edit, not from a fixture that never registered an alarm.
                ui.waitUntil(5_000) { scheduled(target) }
                val (action, cutoff) = match("the owner (.+) before $hour UTC", steps[1])
                require(cutoff == lower)
                openEvent(id, event.date)
                val moved = Regex("moves ${Regex.escape(title)} to $hour UTC").matchEntire(action)
                when {
                    moved != null -> {
                        node("details-edit").performClick()
                        fill("event-hour", instant(day, moved.groupValues[1]).plus(translation).atOffset(utc).toLocalTime().toString())
                        press("event-save")
                        node("event-editor").assertDoesNotExist()
                    }
                    action == "removes the reminder from $title" -> {
                        require(steps[3] == "reopening $title shows no reminder selected")
                        node("details-edit").performClick()
                        press("event-reminders"); press("reminder-${delay(choice).name}"); node("reminder-done").performClick(); press("event-save")
                        node("event-editor").assertDoesNotExist()
                        openEvent(id, event.date)
                        node("details-edit").performClick(); press("event-reminders")
                        ReminderDelay.entries.forEach { node("reminder-${it.name}").assertIsOff() }
                    }
                    action == "deletes $title" -> {
                        require(steps[3] == "$title no longer appears on $day")
                        node("details-delete").performClick(); node("details-delete-confirm").performClick()
                        node("month-bar-$id-${event.date}").assertDoesNotExist()
                    }
                    else -> error("Unknown event change '$action'")
                }
                assertTrue("Fixture edit was not completed before the target", Instant.now() < target)
                shell("input keyevent KEYCODE_HOME")
                observe(title, target, oldEnd, expected = false)
                if (moved != null) {
                    val (newLower, newUpper) = match("exactly one reminder arrives at the new target from $hour through $hour UTC, not before", steps[3])
                    val movedTarget = instant(day, newLower).plus(translation)
                    assertTrue("Moved alarm was not registered", scheduled(movedTarget))
                    if (deviceClock) nextWindow(title, movedTarget, previousCount = 0)
                    observe(title, movedTarget, instant(day, newUpper).plus(translation), expected = true)
                }
            }
        } finally { cleanup(store, title, existing) }
    }

    private fun saveScenario(store: LocalEvents, steps: List<String>, target: Instant) {
        require(steps.size == 4)
        val (scenarioNow, day) = match("reminder access is granted and it is $hour UTC on $date", steps[0])
        val (title, start, elapsedChoice, futureChoice) = match("the owner saves (.+) for $hour UTC that day with (.+) and (.+) reminders", steps[1])
        require(steps[2] == "no reminder for the elapsed $elapsedChoice target is delivered after saving")
        val (oracleTitle, lower, upper, oracleDay) = match("exactly one reminder for (.+) arrives from $hour through $hour UTC on $date inclusive, not before", steps[3])
        require(oracleTitle == title && day == oracleDay)
        val translation = Duration.between(instant(day, lower), target)
        val actualStart = instant(day, start).plus(translation).atOffset(utc)
        val existing = store.all().map { it.id }.toSet()
        assertTrue(posted(title).isEmpty())
        try {
            launch(actualStart.toLocalDate()).use {
                node("create-event").performClick()
                fill("event-title", title); fill("event-hour", actualStart.toLocalTime().toString())
                press("event-reminders"); press("reminder-${delay(elapsedChoice).name}"); press("reminder-${delay(futureChoice).name}")
                node("reminder-done").performClick(); press("event-save"); node("event-editor").assertDoesNotExist()
                val now = Instant.now()
                assertTrue(now >= instant(day, scenarioNow).plus(translation) && now < target)
                shell("input keyevent KEYCODE_HOME")
                observe(title, target, instant(day, upper).plus(translation), expected = true)
            }
        } finally { cleanup(store, title, existing) }
    }
}
