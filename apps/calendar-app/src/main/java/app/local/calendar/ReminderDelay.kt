package app.local.calendar

/** Persisted bits are stable across storage and backup versions. */
enum class ReminderDelay(val label: String, val bit: Int) {
    OneHour("1 hour", 1), FourHours("4 hours", 2), OneDay("1 day", 4), ThreeDays("3 days", 8),
    OneWeek("1 week", 16), TwoWeeks("2 weeks", 32), OneMonth("1 month", 64),
}

internal fun Set<ReminderDelay>.reminderMask(): Int = fold(0) { mask, delay -> mask or delay.bit }

internal fun remindersFromMask(mask: Int): Set<ReminderDelay> {
    val choices = ReminderDelay.entries.filterTo(linkedSetOf()) { mask and it.bit != 0 }
    require(choices.reminderMask() == mask) { "Unknown reminder choices" }
    return choices
}
