package app.local.calendar.acceptance

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.os.UserManager
import androidx.test.platform.app.InstrumentationRegistry
import app.local.calendar.*
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.*

/** Translates the scenario's UTC timeline to a short real alarm run without changing the OS clock. */
abstract class ReminderDeliverySteps {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val notifications = context.getSystemService(NotificationManager::class.java)

    private fun shell(command: String) = ParcelFileDescriptor.AutoCloseInputStream(
        instrumentation.uiAutomation.executeShellCommand(command)
    ).bufferedReader().use { it.readText().trim() }

    private fun instant(date: String, time: String) = LocalDateTime.parse("${date}T$time").toInstant(ZoneOffset.UTC)

    fun runScenario(id: String, steps: List<Pair<String, String>>) {
        when (id) {
            "REMINDERS-001-S04" -> return ReminderAccessFixture(instrumentation).run(steps)
            "REMINDERS-001-S05" -> return ReminderLockScreenFixture(instrumentation).run(steps)
        }
        require(id == "REMINDERS-001-S03") { "Unknown scenario: $id" }
        var start: Instant? = null
        var target: Instant? = null
        var delay: ReminderDelay? = null
        var title = ""
        val date = "(\\d{4}-\\d{2}-\\d{2})"
        val time = "(\\d{2}:\\d{2})"
        var phase = "Given"
        for ((keyword, text) in steps) {
            if (keyword != "And") phase = keyword
            when ("$phase $text") {
                "Given the dedicated phone is offline and has no Google Play services" -> {
                    assertEquals("1", shell("settings get global airplane_mode_on"))
                    assertEquals("0", shell("settings get global wifi_on"))
                    assertTrue(shell("pm list packages com.google.android.gms").isBlank())
                }
                "Given Android is not deferring alarms due to deep sleep during this test" ->
                    assertEquals("ACTIVE", shell("cmd deviceidle get deep"))
                "Given the phone is on and has been unlocked since startup" ->
                    assertTrue(context.getSystemService(UserManager::class.java).isUserUnlocked)
                "Given the Android access needed for reminders is granted" -> {
                    val app = context.packageName
                    shell("pm grant $app android.permission.POST_NOTIFICATIONS")
                    shell("cmd appops set $app SCHEDULE_EXACT_ALARM allow")
                    assertEquals(ReminderAccess.Ready, AndroidReminders.access(context))
                }
                else -> {
                    val fixture = Regex("(.+) starts on $date at $time UTC with only a (.+) reminder").matchEntire(text)
                    val trigger = Regex("the phone clock reaches $date $time UTC with Calendar in the background").matchEntire(text)
                    val oracle = Regex("exactly one reminder for (.+) arrives between $date $time UTC and (\\d+) seconds after it inclusive, not before").matchEntire(text)
                    when {
                        phase == "Given" && fixture != null -> {
                            title = fixture.groupValues[1]
                            start = instant(fixture.groupValues[2], fixture.groupValues[3])
                            delay = ReminderDelay.entries.single { it.label == fixture.groupValues[4] }
                        }
                        phase == "When" && trigger != null -> {
                            target = instant(trigger.groupValues[1], trigger.groupValues[2])
                            shell("input keyevent KEYCODE_HOME")
                            check(shell("dumpsys activity activities").lineSequence().none {
                                "topResumedActivity" in it && context.packageName in it
                            }) { "Calendar is still in the foreground" }
                        }
                        phase == "Then" && oracle != null -> {
                            assertEquals(title, oracle.groupValues[1])
                            assertEquals(target, instant(oracle.groupValues[2], oracle.groupValues[3]))
                            assertDelivery(title, requireNotNull(start), requireNotNull(target), requireNotNull(delay), oracle.groupValues[4].toLong())
                        }
                        else -> error("$id: unmatched step $phase $text")
                    }
                }
            }
        }
    }

    private fun assertDelivery(title: String, start: Instant, target: Instant, delay: ReminderDelay, toleranceSeconds: Long) {
        val actualTarget = Instant.ofEpochSecond(Instant.now().epochSecond + 5)
        val translatedStart = actualTarget.plus(Duration.between(target, start)).atZone(ZoneOffset.UTC)
        val fixture = CalendarEvent(title = title, date = translatedStart.toLocalDate(), time = translatedStart.toLocalTime(),
            originZone = "UTC", reminders = setOf(delay))
        fun posted() = notifications.activeNotifications.filter { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }
        LocalEvents(context).use { store ->
            assertTrue("Fixture notification already present", posted().isEmpty())
            val id = store.save(fixture)
            try {
                AndroidReminders.refresh(context)
                val deadline = actualTarget.plusSeconds(toleranceSeconds)
                while (posted().isEmpty() && Instant.now() < deadline) SystemClock.sleep(50)
                val notification = posted().single()
                assertTrue(notification.postTime in actualTarget.toEpochMilli()..deadline.toEpochMilli())
                assertEquals(actualTarget.toEpochMilli(), notification.notification.`when`)
            } finally {
                posted().forEach { notifications.cancel(it.tag, it.id) }
                store.delete(id)
                AndroidReminders.refresh(context)
            }
        }
    }
}
