package app.local.calendar.acceptance

import android.app.Instrumentation
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.os.UserManager
import android.text.format.DateFormat
import android.view.accessibility.AccessibilityNodeInfo
import app.local.calendar.AndroidReminders
import app.local.calendar.CalendarEvent
import app.local.calendar.LocalEvents
import app.local.calendar.ReminderAccess
import app.local.calendar.ReminderDelay
import app.local.calendar.eventDetailsDate
import app.local.calendar.eventTimeLabel
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Assume.assumeTrue

/** API 35 AOSP SystemUI fixture, not a physical audio/haptics or GrapheneOS test. */
internal class ReminderLockScreenFixture(private val instrumentation: Instrumentation) {
    private val context = instrumentation.targetContext
    private val ui = instrumentation.uiAutomation
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val channel = "event-reminders"

    private fun shell(command: String) = ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(command))
        .bufferedReader().use { it.readText().trim() }

    private fun nodes(root: AccessibilityNodeInfo?): Sequence<AccessibilityNodeInfo> = sequence {
        if (root != null) {
            yield(root)
            repeat(root.childCount) { yieldAll(nodes(root.getChild(it))) }
        }
    }

    private fun waitFor(message: String, condition: () -> Boolean) {
        val until = SystemClock.elapsedRealtime() + 8_000
        while (!condition()) {
            check(SystemClock.elapsedRealtime() < until) { message }
            SystemClock.sleep(150)
        }
    }

    private fun selectChannelMode(label: String) {
        val app = context.packageName
        shell("am start -W -a android.settings.CHANNEL_NOTIFICATION_SETTINGS --es android.provider.extra.APP_PACKAGE $app --es android.provider.extra.CHANNEL_ID $channel")
        waitFor("Cannot select $label in Android channel settings") {
            nodes(ui.rootInActiveWindow).firstOrNull { it.packageName == "com.android.settings" && it.text?.toString() == label }
                ?.let { it.isSelected || it.performAction(AccessibilityNodeInfo.ACTION_CLICK) ||
                    it.parent?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true } == true
        }
    }

    private fun withSetting(scope: String, key: String, value: String, block: () -> Unit) {
        val old = shell("settings get $scope $key")
        try {
            shell("settings put $scope $key $value")
            assertEquals(value, shell("settings get $scope $key"))
            block()
        } finally {
            shell(if (old == "null") "settings delete $scope $key" else "settings put $scope $key $old")
        }
    }

    fun run(steps: List<Pair<String, String>>) {
        assumeTrue("NOT_RUN: lock-screen fixture requires the dedicated AOSP test AVD",
            shell("getprop ro.boot.qemu.avd_name") == "events-001-f07-test" && !keyguard.isKeyguardSecure)
        assertEquals("1", shell("settings get global airplane_mode_on"))
        assertEquals("0", shell("settings get global wifi_on"))
        assertTrue(shell("pm list packages com.google.android.gms").isBlank())
        assertEquals("ACTIVE", shell("cmd deviceidle get deep"))
        assertTrue(context.getSystemService(UserManager::class.java).isUserUnlocked)

        val fixture = Regex("(.+) starts at (\\d{2}:\\d{2}) on (\\d{4}-\\d{2}-\\d{2}) in the current phone zone with description (.+) and a (.+) reminder")
        val (title, time, date, description, choice) = requireNotNull(fixture.matchEntire(steps[2].second)).destructured
        require(steps.map { it.second } == listOf(
            "the dedicated phone is offline and has no Google Play services",
            "Android is not deferring alarms due to deep sleep during this test",
            steps[2].second,
            "Android access is granted and Android is configured to hide notifications on the lock screen",
            "Android is configured for silent reminders without vibration",
            "the target time passes while the phone is locked after its first unlock since startup",
            "no $title reminder is displayed on the lock screen, not even a generic notification",
            "the reminder makes no sound and does not vibrate",
            "the owner unlocks the phone after the 60-second delivery window and opens the notification shade",
            "the reminder shows $title and the occurrence date and time, without $description",
        )) { "Unmatched lock-screen scenario steps" }
        val delay = ReminderDelay.entries.single { it.label == choice }
        val zone = ZoneId.systemDefault()
        val start = LocalDateTime.parse("${date}T$time").atZone(zone).toInstant()
        require(delay == ReminderDelay.OneHour)
        val scenarioTarget = start.minusSeconds(3600)
        val previouslyDisabled = shell("locksettings get-disabled") == "true"
        val app = context.packageName
        shell("pm grant $app android.permission.POST_NOTIFICATIONS")
        shell("cmd appops set --uid $app SCHEDULE_EXACT_ALARM allow")
        assertEquals(ReminderAccess.Ready, AndroidReminders.access(context))
        val previousImportance = notifications.getNotificationChannel(channel).importance
        check(previousImportance == NotificationManager.IMPORTANCE_DEFAULT || previousImportance == NotificationManager.IMPORTANCE_LOW)
        withSetting("secure", "lock_screen_show_notifications", "0") {
            withSetting("system", "screen_off_timeout", "180000") {
                try {
                    shell("locksettings set-disabled false")
                    selectChannelMode("Silent")
                    waitFor("Android did not set the reminder channel to silent") {
                        val settings = notifications.getNotificationChannel(channel)
                        settings.importance == NotificationManager.IMPORTANCE_LOW && !settings.shouldVibrate()
                    }
                    observeDelivery(title, description, start, scenarioTarget, zone, delay)
                } finally {
                    shell("cmd statusbar collapse")
                    shell("wm dismiss-keyguard")
                    if (previousImportance == NotificationManager.IMPORTANCE_DEFAULT) selectChannelMode("Default")
                    shell("input keyevent KEYCODE_HOME")
                    shell("locksettings set-disabled $previouslyDisabled")
                }
            }
        }
    }

    private fun observeDelivery(title: String, description: String, start: Instant, scenarioTarget: Instant,
                                zone: ZoneId, delay: ReminderDelay) {
        val actualTarget = Instant.ofEpochSecond(Instant.now().epochSecond + 12)
        // Translate both scenario instants together; preserve the elapsed delay and phone zone.
        val actualStart = start.plusMillis(actualTarget.toEpochMilli() - scenarioTarget.toEpochMilli()).atZone(zone)
        val event = CalendarEvent(title = title, description = description, date = actualStart.toLocalDate(),
            time = actualStart.toLocalTime(), originZone = zone.id, reminders = setOf(delay))
        val locale = context.resources.configuration.locales[0]
        val expectedBody = "${eventDetailsDate(event, locale)} · ${eventTimeLabel(event.time.toString(), locale, DateFormat.is24HourFormat(context))}"
        fun posted() = notifications.activeNotifications.filter { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }
        LocalEvents(context).use { store ->
            assertTrue("Fixture notification already present", posted().isEmpty())
            val id = store.save(event)
            try {
                AndroidReminders.refresh(context)
                shell("input keyevent KEYCODE_SLEEP")
                SystemClock.sleep(900)
                shell("input keyevent KEYCODE_WAKEUP")
                waitFor("Android keyguard did not show") { keyguard.isKeyguardLocked }
                assertTrue("Phone did not lock before target", Instant.now() < actualTarget)
                val deadline = actualTarget.plusSeconds(60)
                do {
                    assertTrue("Keyguard unlocked during observation", keyguard.isKeyguardLocked)
                    val root = checkNotNull(ui.rootInActiveWindow) { "No observable lock-screen window" }
                    assertEquals("com.android.systemui", root.packageName.toString())
                    assertFalse("A reminder or notification row appeared on keyguard", nodes(root).any {
                        it.isVisibleToUser && (it.text?.toString() == title || it.contentDescription?.contains(title) == true ||
                            it.viewIdResourceName == "com.android.systemui:id/expandableNotificationRow")
                    })
                    SystemClock.sleep(250)
                } while (Instant.now() <= deadline)
                val reminder = posted().single()
                assertTrue("Reminder posted outside its window", reminder.postTime in actualTarget.toEpochMilli()..deadline.toEpochMilli())
                val alerts = shell("logcat -b events -d -s notification_alert:I")
                assertFalse("Android reported sound or vibration for this reminder", alerts.lineSequence().any {
                    it.contains("[${reminder.key},") && !it.substringAfter("[${reminder.key},").startsWith("0,0,")
                })
                shell("wm dismiss-keyguard")
                waitFor("Android did not unlock") { !keyguard.isKeyguardLocked }
                shell("cmd statusbar expand-notifications")
                waitFor("Reminder title and occurrence date/time not shown without its description") {
                    val texts = nodes(ui.rootInActiveWindow).filter { it.isVisibleToUser }.mapNotNull { it.text?.toString() }.toList()
                    title in texts && expectedBody in texts && texts.none { description in it }
                }
            } finally {
                posted().forEach { notifications.cancel(it.tag, it.id) }
                store.delete(id)
                AndroidReminders.refresh(context)
            }
        }
    }
}
