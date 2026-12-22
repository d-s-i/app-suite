package app.local.calendar

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.UserManager
import android.provider.Settings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import androidx.annotation.RequiresApi
import kotlin.concurrent.thread

internal enum class ReminderAccess(val unavailableReason: String? = null) {
    Ready,
    Notifications("notifications are disabled"),
    ExactAlarms("exact alarms are not allowed"),
}

internal object AndroidReminders {
    private const val CHANNEL = "event-reminders"
    private const val TARGET = "reminder-target"
    private const val PENDING = "pending"
    private const val TARGETS = "pending-targets"
    private val lock = Any()

    fun access(context: Context): ReminderAccess {
        val notifications = context.getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(NotificationChannel(CHANNEL, "Event reminders", NotificationManager.IMPORTANCE_DEFAULT))
        if (!notificationsEnabled(notifications)) return ReminderAccess.Notifications
        return timingAccess(context)
    }

    private fun notificationsEnabled(manager: NotificationManager): Boolean =
        manager.areNotificationsEnabled() && manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

    private fun timingAccess(context: Context): ReminderAccess {
        if (Build.VERSION.SDK_INT < 31) return ReminderAccess.Ready
        return exactAlarmAccess(context.getSystemService(AlarmManager::class.java))
    }

    @RequiresApi(31)
    private fun exactAlarmAccess(manager: AlarmManager): ReminderAccess =
        if (manager.canScheduleExactAlarms()) ReminderAccess.Ready else ReminderAccess.ExactAlarms

    fun settings(context: Context, access: ReminderAccess) {
        if (access == ReminderAccess.Ready) return
        context.startActivity(missingAccessSettings(context, access))
    }

    private fun missingAccessSettings(context: Context, access: ReminderAccess): Intent =
        if (access == ReminderAccess.Notifications) notificationSettings(context)
        else Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))

    private fun notificationSettings(context: Context): Intent =
        if (context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName).putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL)
        } else Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

    private fun pending(context: Context, target: Long, flags: Int): PendingIntent? = PendingIntent.getBroadcast(
        context, 0, Intent(context, ReminderAlarmReceiver::class.java)
            .setData(Uri.parse("calendar-reminder:$target")).putExtra(TARGET, target), flags or PendingIntent.FLAG_IMMUTABLE)

    private fun state(context: Context) = context.getSharedPreferences("reminder-delivery", Context.MODE_PRIVATE)

    fun refresh(context: Context) = synchronized(lock) {
        if (!context.getSystemService(UserManager::class.java).isUserUnlocked) return@synchronized
        schedule(context, readEvents(context), Instant.now())
    }

    private fun readEvents(context: Context): List<CalendarEvent> =
        runCatching { LocalEvents(context).use { it.all() } }.getOrDefault(emptyList())

    private fun scheduled(context: Context): Set<Instant> {
        val prefs = state(context)
        val millis = prefs.getStringSet(TARGETS, emptySet()).orEmpty().map(String::toLong) + prefs.getLong(PENDING, 0)
        return millis.filter { it > 0 }.mapTo(mutableSetOf(), Instant::ofEpochMilli)
    }

    private fun record(context: Context, targets: Set<Instant>) {
        state(context).edit().remove(PENDING).putStringSet(TARGETS, targets.mapTo(mutableSetOf()) { it.toEpochMilli().toString() }).commit()
    }

    private fun schedule(context: Context, events: List<CalendarEvent>, from: Instant) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val old = scheduled(context)
        val deferred = old.filter { it <= from }.filter { existingAlarm(context, it) != null }.toSet()
        val desired = if (access(context) == ReminderAccess.Ready)
            desiredReminderTargets(events, deferred, from, ZoneId.systemDefault()) else emptySet()
        (old - desired).forEach { cancelAlarm(context, manager, it) }
        val registered = (desired intersect deferred) + (desired - deferred).filter { registerAlarm(context, manager, it) }
        record(context, registered)
    }

    private fun existingAlarm(context: Context, target: Instant) =
        pending(context, target.toEpochMilli(), PendingIntent.FLAG_NO_CREATE)

    private fun cancelAlarm(context: Context, manager: AlarmManager, target: Instant) {
        existingAlarm(context, target)?.let { manager.cancel(it); it.cancel() }
    }

    private fun registerAlarm(context: Context, manager: AlarmManager, target: Instant): Boolean {
        val millis = target.toEpochMilli()
        val alarm = checkNotNull(pending(context, millis, PendingIntent.FLAG_UPDATE_CURRENT))
        return try {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, alarm)
            true
        } catch (_: SecurityException) {
            alarm.cancel()
            false
        }
    }

    fun deliver(context: Context, millis: Long) = synchronized(lock) {
        val now = Instant.now()
        val target = Instant.ofEpochMilli(millis)
        val targets = scheduled(context)
        if (!isScheduledReminderDue(target, now, targets)) return@synchronized
        record(context, targets - target)
        existingAlarm(context, target)?.cancel()
        val events = readEvents(context)
        publishDueReminders(context, events, target)
        schedule(context, events, now.plusMillis(1))
    }

    private fun publishDueReminders(context: Context, events: List<CalendarEvent>, target: Instant) {
        if (access(context) != ReminderAccess.Ready) return
        remindersDueAt(events, target, ZoneId.systemDefault()).forEach { notify(context, it, target) }
    }

    private fun notify(context: Context, event: CalendarEvent, target: Instant) {
        val shown = event.inDisplayZone(ZoneId.systemDefault())
        val locale = context.resources.configuration.locales[0]
        val relative = relativeEventDateLabel(shown.date, LocalDate.now(ZoneId.systemDefault()), locale)
        val time = reminderTimeText(shown, context)
        val notification = Notification.Builder(context,CHANNEL)
            .setSmallIcon(R.drawable.ic_calendar_notification)
            .setContentTitle(event.title).setContentText("$relative · $time")
            .setCategory(Notification.CATEGORY_REMINDER).setVisibility(Notification.VISIBILITY_PRIVATE)
            .setWhen(target.toEpochMilli()).setAutoCancel(true).build()
        context.getSystemService(NotificationManager::class.java)
            .notify("${event.id}:${event.nominalDate ?: event.date}:$target", 1, notification)
    }

    private fun reminderTimeText(event: CalendarEvent, context: Context): String =
        if (event.time == null) "All day" else eventTimeLabel(event.time.toString(),
            context.resources.configuration.locales[0], android.text.format.DateFormat.is24HourFormat(context))

    internal fun target(intent: Intent) = intent.getLongExtra(TARGET, 0)
}

private val reminderEnvironmentActions = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_TIMEZONE_CHANGED)

class ReminderEnvironmentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in reminderEnvironmentActions) return
        val result = goAsync()
        thread { try { AndroidReminders.refresh(context) } finally { result.finish() } }
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        thread { try { AndroidReminders.deliver(context, AndroidReminders.target(intent)) } finally { result.finish() } }
    }
}
