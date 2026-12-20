package app.local.calendar

import androidx.compose.runtime.mutableStateOf
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Keyed by the edited event ID in Compose; dialogs/errors keep their separate lifetimes. */
internal class EventEditorState(date: LocalDate, zone: String, existing: CalendarEvent?) {
    private val initialEnd = date.atTime(8, 0).atZone(ZoneId.of(zone)).plusHours(1)
    val title = mutableStateOf(existing?.title ?: "")
    val description = mutableStateOf(existing?.description ?: "")
    val reminders = mutableStateOf(existing?.reminders.orEmpty())

    fun selectReminder(delay: ReminderDelay, selected: Boolean) {
        reminders.value = if (selected) reminders.value + delay else reminders.value - delay
    }
    val startDate = mutableStateOf((existing?.date ?: date).toString())
    val endDate = mutableStateOf((existing?.endDate ?: initialEnd.toLocalDate()).toString())
    val allDay = mutableStateOf(existing != null && existing.time == null)
    val startHour = mutableStateOf(existing?.time?.toString() ?: "08:00")
    val endHour = mutableStateOf(existing?.endTime?.toString() ?: initialEnd.toLocalTime().toString())
    val endEdited = mutableStateOf(existing != null && (existing.time == null || !existing.hasDefaultTimedEnd()))
    val repeatUnit = mutableStateOf(existing?.recurrence?.unit?.name?.lowercase() ?: "none")
    val repeatInterval = mutableStateOf(existing?.recurrence?.interval?.toString() ?: "1")
    val monthlyTarget = mutableStateOf(existing?.recurrence?.monthTarget
        ?: MonthlyTarget(dayOfMonth = (existing?.date ?: date).dayOfMonth))
    val monthlyTargetTouched = mutableStateOf(existing?.recurrence?.monthTarget != null)

    fun proposeEnd(newDate: String, newHour: String, zone: String) {
        if (!endEdited.value) proposedTimedEnd(newDate, newHour, zone)?.let { (date, hour) ->
            endDate.value = date
            endHour.value = hour
        }
    }

    fun setAllDay(value: Boolean, zone: String) {
        allDay.value = value
        if (!value) {
            endEdited.value = false
            proposeEnd(startDate.value, startHour.value, zone)
        } else if (!endEdited.value) endDate.value = startDate.value
    }

    fun changeStartDate(value: String, zone: String) {
        startDate.value = value
        if (!monthlyTargetTouched.value) runCatching { LocalDate.parse(value).dayOfMonth }.getOrNull()?.let {
            monthlyTarget.value = MonthlyTarget(dayOfMonth = it)
        }
        if (allDay.value && !endEdited.value) endDate.value = value else proposeEnd(value, startHour.value, zone)
    }

    fun changeStartHour(value: String, zone: String) {
        startHour.value = value
        proposeEnd(startDate.value, value, zone)
    }

    fun chooseDialTime(target: String, chosen: LocalTime, zone: String) {
        if (target == "start") changeStartHour(chosen.toString(), zone) else changeEndHour(chosen.toString())
    }

    fun changeEndDate(value: String) { endEdited.value = true; endDate.value = value }
    fun changeEndHour(value: String) { endEdited.value = true; endHour.value = value }

    fun changeRepeatUnit(index: Int) {
        val unit = listOf("days", "weeks", "months")[index]
        if (unit != repeatUnit.value) {
            repeatUnit.value = unit
            repeatInterval.value = adjustedRepeatInterval(repeatInterval.value, unit)
        }
    }
}
