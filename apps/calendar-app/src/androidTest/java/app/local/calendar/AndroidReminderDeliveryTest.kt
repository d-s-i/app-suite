package app.local.calendar

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class AndroidReminderDeliveryTest {
    @Test fun savedEventTriggersOneRealAndroidNotification() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        fun shell(command: String) = ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand(command)
        ).bufferedReader().use { it.readText() }
        val app = context.packageName
        assertEquals("1", shell("settings get global airplane_mode_on").trim())
        assertEquals("0", shell("settings get global wifi_on").trim())
        assertTrue(shell("pm list packages com.google.android.gms").isBlank())
        shell("pm grant $app android.permission.POST_NOTIFICATIONS")
        shell("cmd appops set $app SCHEDULE_EXACT_ALARM allow")
        assertEquals(ReminderAccess.Ready, AndroidReminders.access(context))
        val manager = context.getSystemService(NotificationManager::class.java)
        val title = "Reminder delivery fixture"
        LocalEvents(context).use { store ->
            val target = Instant.ofEpochSecond(Instant.now().epochSecond + 9)
            val start = target.plusSeconds(3600).atZone(ZoneId.systemDefault())
            val id = store.save(CalendarEvent(title = title, description = "must not appear", date = start.toLocalDate(),
                time = start.toLocalTime(), originZone = start.zone.id, reminders = setOf(ReminderDelay.OneHour)))
            try {
                AndroidReminders.refresh(context)
                fun notifications() = manager.activeNotifications.filter { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }
                assertTrue("Reminder must not be posted when scheduled", notifications().isEmpty())
                val deadline = SystemClock.elapsedRealtime() + 30_000
                while (notifications().isEmpty() && SystemClock.elapsedRealtime() < deadline) Thread.sleep(100)
                val posted = notifications().single()
                assertTrue("Reminder must not arrive early", posted.postTime >= target.toEpochMilli())
                assertTrue("Reminder arrived outside the delivery window", posted.postTime <= target.toEpochMilli() + 60_000)
                assertEquals(target.toEpochMilli(), posted.notification.`when`)
                assertFalse(posted.notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("must not appear"))
            } finally {
                manager.activeNotifications.filter { it.notification.extras.getString(Notification.EXTRA_TITLE) == title }
                    .forEach { manager.cancel(it.tag, it.id) }
                store.delete(id)
                AndroidReminders.refresh(context)
            }
        }
    }
}
