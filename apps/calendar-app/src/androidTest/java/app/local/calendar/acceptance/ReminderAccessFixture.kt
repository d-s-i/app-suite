package app.local.calendar.acceptance

import android.app.Instrumentation
import android.app.Notification
import android.app.NotificationManager
import android.graphics.Rect
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import app.local.calendar.AndroidReminders
import app.local.calendar.CalendarEvent
import app.local.calendar.LocalEvents
import app.local.calendar.ReminderAccess
import app.local.calendar.ReminderDelay
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Assume.assumeTrue

/** Revocation happens before this instrumentation process starts. Grants use Calendar's Settings route. */
internal class ReminderAccessFixture(instrumentation: Instrumentation) {
    private val context = instrumentation.targetContext
    private val app = context.packageName
    private val ui = instrumentation.uiAutomation
    private val notifications = context.getSystemService(NotificationManager::class.java)

    private fun shell(command: String) = ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(command))
        .bufferedReader().use { it.readText().trim() }

    private fun nodes(root: AccessibilityNodeInfo?): Sequence<AccessibilityNodeInfo> = sequence {
        if (root != null) {
            yield(root)
            repeat(root.childCount) { yieldAll(nodes(root.getChild(it))) }
        }
    }

    private fun node(label: String, pkg: String = app, matches: (AccessibilityNodeInfo) -> Boolean = { true }): AccessibilityNodeInfo {
        val until = SystemClock.elapsedRealtime() + 8_000
        do {
            nodes(ui.rootInActiveWindow).firstOrNull {
                it.packageName?.toString() == pkg && it.isVisibleToUser &&
                    (it.text?.toString() == label || it.contentDescription?.toString() == label) && matches(it)
            }?.let { return it }
            SystemClock.sleep(120)
        } while (SystemClock.elapsedRealtime() < until)
        error("Missing visible $pkg control: $label")
    }

    private fun tap(node: AccessibilityNodeInfo) {
        val bounds = Rect().also(node::getBoundsInScreen)
        check(!bounds.isEmpty)
        shell("input tap ${bounds.centerX()} ${bounds.centerY()}")
    }

    private data class AccessStage(val name: String, val access: ReminderAccess, val notice: String, val setting: String)

    fun run(steps: List<Pair<String, String>>) {
        val fixture = Regex("(.+) has a future (.+) reminder and (.+) is unavailable in Android")
        val (title, choice, access) = requireNotNull(fixture.matchEntire(steps[2].second)).destructured
        val result = Regex("the same reminder is delivered within (\\d+) seconds after its target time, not before, without editing (.+) again")
        val (seconds, unchangedTitle) = requireNotNull(result.matchEntire(steps.last().second)).destructured
        require(title == unchangedTitle)
        require(steps.map { it.second } == listOf(
            "the dedicated phone is offline and has no Google Play services",
            "Android is not deferring alarms due to deep sleep during this test",
            steps[2].second,
            "the owner opens $title reminder settings",
            "the $choice reminder is still selected",
            "Calendar reports that delivery is unavailable and offers to open Android settings",
            "the owner opens Android settings from that notice and grants the missing access before the target time",
            steps.last().second,
        )) { "Unmatched missing-access scenario steps" }
        val (stage, missing, notice, setting) = when (access) {
            "notification delivery" -> AccessStage("notifications", ReminderAccess.Notifications, "notifications are disabled", "All Calendar notifications")
            "reliable reminder timing" -> AccessStage("exact-alarms", ReminderAccess.ExactAlarms, "exact alarms are not allowed", "Allow setting alarms and reminders")
            else -> error("Unknown access: $access")
        }
        assumeTrue("NOT_RUN: stage this permission denial before starting instrumentation (see Calendar README)",
            InstrumentationRegistry.getArguments().getString("reminderAccessFixture") == stage)
        assertEquals("events-001-f07-test", shell("getprop ro.boot.qemu.avd_name"))
        assertEquals("1", shell("settings get global airplane_mode_on"))
        assertEquals("0", shell("settings get global wifi_on"))
        assertTrue(shell("pm list packages com.google.android.gms").isBlank())
        assertEquals("ACTIVE", shell("cmd deviceidle get deep"))
        assertEquals("Permission denial was not staged", missing, AndroidReminders.access(context))
        if (missing == ReminderAccess.Notifications) {
            assertFalse(notifications.areNotificationsEnabled())
            assertTrue(context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms())
        } else assertTrue(notifications.areNotificationsEnabled())
        val delay = ReminderDelay.entries.single { it.label == choice }
        require(delay == ReminderDelay.OneHour)
        val target = Instant.ofEpochSecond(Instant.now().epochSecond + 30)
        val starts = target.plusSeconds(3600).atZone(ZoneId.systemDefault())
        val event = CalendarEvent(title = title, date = starts.toLocalDate(), time = starts.toLocalTime(),
            originZone = starts.zone.id, reminders = setOf(delay))
        fun posted() = notifications.activeNotifications.filter { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }
        LocalEvents(context).use { store ->
            assertTrue(posted().isEmpty())
            val id = store.save(event)
            try {
                shell("am start -W -f 0x10008000 -n $app/.MainActivity")
                tap(node(title) { it.text?.toString() == title })
                tap(node("Edit"))
                tap(node("Add reminder"))
                assertTrue("Reminder choice was not retained", generateSequence(node("$choice before")) { it.parent }.any { it.isChecked })
                node("Reminder delivery is unavailable: $notice.")
                tap(node("Open Android settings"))
                val toggle = node(setting, "com.android.settings")
                if (missing == ReminderAccess.ExactAlarms) {
                    ui.waitForIdle(500, 3000)
                    tap(node(setting, "com.android.settings"))
                } else {
                    val row = generateSequence(toggle) { it.parent }.firstOrNull { it.isClickable }
                    check(row?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) { "Could not toggle $setting" }
                }
                val grantDeadline = SystemClock.elapsedRealtime() + 5_000
                while (AndroidReminders.access(context) != ReminderAccess.Ready) {
                    check(SystemClock.elapsedRealtime() < grantDeadline) { "Android Settings did not grant $access" }
                    SystemClock.sleep(120)
                }
                assertTrue("Access restoration exceeded fixture lead time", Instant.now() < target)
                shell("input keyevent KEYCODE_BACK")
                node("$choice before")
                shell("input keyevent KEYCODE_HOME")
                val deadline = target.plusSeconds(seconds.toLong())
                while (posted().isEmpty() && Instant.now() <= deadline) SystemClock.sleep(80)
                val reminder = posted().single()
                assertTrue(reminder.postTime in target.toEpochMilli()..deadline.toEpochMilli())
                assertEquals(target.toEpochMilli(), reminder.notification.`when`)
                assertTrue(reminder.tag.startsWith("$id:"))
                assertEquals(choice, store.all().single { it.id == id }.reminders.single().label)
            } finally {
                posted().forEach { notifications.cancel(it.tag, it.id) }
                store.delete(id)
                AndroidReminders.refresh(context)
                shell("input keyevent KEYCODE_HOME")
            }
        }
    }
}
