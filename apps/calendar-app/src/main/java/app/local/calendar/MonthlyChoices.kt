package app.local.calendar

import app.suite.design.SuiteWheelPicker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.defaultNorm

internal fun recurrenceUnitIndex(unit: String): Int = when (unit) {
    "days" -> 0
    "weeks" -> 1
    else -> 2
}

@Composable
internal fun RecurrenceUnitChoice(unit: String, width: Dp, onSelect: (Int) -> Unit) {
    SuiteWheelPicker(listOf("Day", "Week", "Month"),
        recurrenceUnitIndex(unit), onSelect,
        tag = "event-repeat-unit", modifier = Modifier.width(width).height(48.dp), step = 32.dp,
        title = "Repeat by")
}

/** Monthly controls wrap onto separate lines at enlarged font scales; day/week stays on its approved inline row. */
internal fun patternIndex(target: MonthlyTarget): Int = if (target.dayOfMonth != null) 0 else 1
internal fun patternWidth(stacked: Boolean): Dp = if (stacked) 180.dp else 116.dp

internal fun patternTarget(choice: Int, date: LocalDate): MonthlyTarget =
    if (choice == 0) MonthlyTarget(dayOfMonth = date.dayOfMonth)
    else MonthlyTarget(ordinal = 1, weekday = date.dayOfWeek)

@Composable
internal fun MonthlyPatternFields(target: MonthlyTarget, defaultDate: LocalDate, stacked: Boolean,
    onSelect: (MonthlyTarget) -> Unit) {
    MonthlyPatternMode(target, defaultDate, stacked, onSelect)
    StackedDayChoice(target, stacked, onSelect)
    WeekdayPatternChoice(target, stacked, onSelect)
}

@Composable
private fun MonthlyPatternMode(target: MonthlyTarget, defaultDate: LocalDate, stacked: Boolean,
    onSelect: (MonthlyTarget) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 40.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText("On", style = ProtonTheme.typography.defaultNorm)
        SuiteWheelPicker(listOf("Day", "Weekday"), patternIndex(target),
            onSelect = { onSelect(patternTarget(it, defaultDate)) },
            tag = "event-month-pattern", modifier = Modifier.width(patternWidth(stacked)).height(48.dp), step = 32.dp,
            title = "Repeat on")
        if (!stacked) target.dayOfMonth?.let { day -> DayTarget(day, 64.dp, onSelect) }
    }
}

@Composable
private fun StackedDayChoice(target: MonthlyTarget, stacked: Boolean, onSelect: (MonthlyTarget) -> Unit) {
    if (stacked) target.dayOfMonth?.let { day ->
        Row(Modifier.fillMaxWidth().padding(start = 40.dp, bottom = 8.dp)) { DayTarget(day, 96.dp, onSelect) }
    }
}

@Composable
private fun WeekdayPatternChoice(target: MonthlyTarget, stacked: Boolean, onSelect: (MonthlyTarget) -> Unit) {
    if (target.dayOfMonth == null) WeekdayPatternLayout(target, stacked, onSelect)
}

@Composable
private fun WeekdayPatternLayout(target: MonthlyTarget, stacked: Boolean, onSelect: (MonthlyTarget) -> Unit) {
    if (stacked) {
        Column(Modifier.fillMaxWidth().padding(start = 40.dp, bottom = 8.dp)) {
            OrdinalTarget(target, 192.dp, onSelect)
            Spacer(Modifier.height(8.dp))
            WeekdayTarget(target, 192.dp, onSelect)
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(start = 40.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrdinalTarget(target, 112.dp, onSelect)
            WeekdayTarget(target, 120.dp, onSelect)
        }
    }
}

@Composable
private fun DayTarget(day: Int, width: Dp, onSelect: (MonthlyTarget) -> Unit) {
    SuiteWheelPicker((1..31).map(Int::toString), day - 1,
        onSelect = { onSelect(MonthlyTarget(dayOfMonth = it + 1)) },
        tag = "event-month-day", modifier = Modifier.width(width).height(48.dp), title = "Day of month")
}

internal fun ordinalIndex(ordinal: Int?): Int = if (ordinal == -1) 5 else requireNotNull(ordinal) - 1
internal fun ordinalFromIndex(index: Int): Int = if (index == 5) -1 else index + 1

@Composable
private fun OrdinalTarget(target: MonthlyTarget, width: Dp, onSelect: (MonthlyTarget) -> Unit) {
    val ranks = listOf("First", "Second", "Third", "Fourth", "Fifth", "Last")
    SuiteWheelPicker(ranks, ordinalIndex(target.ordinal),
        onSelect = { onSelect(MonthlyTarget(ordinal = ordinalFromIndex(it), weekday = target.weekday)) },
        tag = "event-month-ordinal", modifier = Modifier.width(width).height(48.dp), title = "Which week?")
}

@Composable
private fun WeekdayTarget(target: MonthlyTarget, width: Dp, onSelect: (MonthlyTarget) -> Unit) {
    SuiteWheelPicker(DayOfWeek.entries.map { it.name.lowercase().replaceFirstChar(Char::uppercaseChar) },
        requireNotNull(target.weekday).value - 1,
        onSelect = { onSelect(MonthlyTarget(ordinal = target.ordinal, weekday = DayOfWeek.of(it + 1))) },
        tag = "event-month-weekday", modifier = Modifier.width(width).height(48.dp), title = "Day of week")
}
