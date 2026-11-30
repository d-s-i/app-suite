package app.local.calendar

import app.suite.design.SuiteColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import me.proton.core.compose.theme.ProtonTheme

internal fun monthGridSegments(width: Float, height: Float): List<GridSegment> = buildList {
    for (row in 0..5) add(GridSegment(Offset(0f, height * row / 6), Offset(width, height * row / 6)))
    for (col in 1..6) add(GridSegment(Offset(width * col / 7, 0f), Offset(width * col / 7, height)))
}

internal fun monthDateColor(today: Boolean, sameMonth: Boolean, accent: Color, muted: Color, ink: Color): Color = when {
    today -> accent
    !sameMonth -> muted
    else -> ink
}

internal data class MonthBarPalette(val fill: Color, val ink: Color, val strip: Color)

internal fun monthBarPalette(past: Boolean, accent: Color, muted: Color,
    weak: Color, weakPressed: Color, strip: Color): MonthBarPalette = MonthBarPalette(
    fill = if (past) weak else accent,
    ink = if (past) muted else Color.White,
    strip = if (past) weakPressed else strip,
)

@Composable
internal fun MonthWeekdayHeaders(locale: Locale) {
    val muted = SuiteColors.current().Muted
    Row(Modifier.fillMaxWidth().height(24.dp).testTag("weekday-headers"), verticalAlignment = Alignment.CenterVertically) {
        DayOfWeek.entries.forEach { day ->
            BasicText(day.getDisplayName(DateTextStyle.SHORT, locale).take(1),
                Modifier.weight(1f).testTag("weekday-${day.value}")
                    .semantics { contentDescription = day.getDisplayName(DateTextStyle.FULL, locale) },
                style = TextStyle(color = muted, fontSize = 12.sp, textAlign = TextAlign.Center))
        }
    }
}

@Composable
internal fun MonthWeekRows(dates: List<LocalDate>, month: YearMonth, today: LocalDate, locale: Locale,
    rowHeight: Dp, titleStyle: TextStyle, events: List<CalendarEvent>,
    onDate: (LocalDate) -> Unit, onEvent: (CalendarEvent) -> Unit, modifier: Modifier) {
    val line = SuiteColors.current().Line
    Column(modifier.fillMaxWidth().testTag("month-grid").drawBehind {
        monthGridSegments(size.width, size.height).forEach { drawLine(line, it.from, it.to, 1.dp.toPx()) }
    }) {
        dates.chunked(7).forEach { week ->
            MonthWeek(week, month, today, locale, rowHeight, titleStyle, events, onDate, onEvent,
                Modifier.weight(1f))
        }
    }
}

@Composable
private fun MonthWeek(week: List<LocalDate>, month: YearMonth, today: LocalDate, locale: Locale,
    rowHeight: Dp, titleStyle: TextStyle, events: List<CalendarEvent>,
    onDate: (LocalDate) -> Unit, onEvent: (CalendarEvent) -> Unit, modifier: Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cellWidth = maxWidth / 7
        val slots = ((maxHeight - 27.dp).value / rowHeight.value).toInt().coerceAtLeast(2)
        val layout = monthWeekBars(events, week, slots)
        MonthDateCells(week, month, today, locale, onDate)
        MonthBars(layout.visible, week, today, cellWidth, rowHeight, titleStyle, onEvent)
        MonthOverflow(layout.hidden, week, slots, cellWidth, rowHeight, onDate)
    }
}

@Composable
private fun MonthDateCells(week: List<LocalDate>, month: YearMonth, today: LocalDate, locale: Locale,
    onDate: (LocalDate) -> Unit) {
    Row(Modifier.fillMaxSize()) {
        week.forEach { date -> MonthDateCell(date, month, today, locale, onDate, Modifier.weight(1f)) }
    }
}

@Composable
private fun MonthDateCell(date: LocalDate, month: YearMonth, today: LocalDate, locale: Locale,
    onDate: (LocalDate) -> Unit, modifier: Modifier) {
    val colors = SuiteColors.current()
    val isToday = date == today
    Box(modifier.fillMaxHeight().testTag("date-$date")
        .semantics { contentDescription = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)) }
        .clickable { onDate(date) }.drawBehind {
            if (isToday) drawRoundRect(colors.Accent,
                topLeft = Offset((size.width - 21.dp.toPx()) / 2, 4.dp.toPx()),
                size = Size(21.dp.toPx(), 20.dp.toPx()), cornerRadius = CornerRadius(5.dp.toPx()),
                style = Stroke(1.dp.toPx()))
        }) {
        BasicText(date.dayOfMonth.toString(), Modifier.align(Alignment.TopCenter).zIndex(1f)
            .paddingFromBaseline(top = 18.dp).testTag("number-$date").clickable { onDate(date) },
            style = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp,
                color = monthDateColor(isToday, date.month == month.month, colors.Accent, colors.Muted, colors.Ink)))
    }
}

@Composable
private fun MonthBars(bars: List<MonthWeekBar>, week: List<LocalDate>, today: LocalDate,
    cellWidth: Dp, rowHeight: Dp, titleStyle: TextStyle, onEvent: (CalendarEvent) -> Unit) {
    bars.forEach { bar -> MonthBar(bar, week, today, cellWidth, rowHeight, titleStyle, onEvent) }
}

/** A multiday bar retains one title and remains clickable on every covered date. */
@Composable
private fun MonthBar(bar: MonthWeekBar, week: List<LocalDate>, today: LocalDate,
    cellWidth: Dp, rowHeight: Dp, titleStyle: TextStyle, onEvent: (CalendarEvent) -> Unit) {
    val colors = SuiteColors.current()
    val proton = ProtonTheme.colors
    val palette = monthBarPalette(bar.event.endDate < today, colors.Accent, colors.Muted,
        proton.interactionWeakNorm, proton.interactionWeakPressed, proton.brandDarken20)
    val first = week[bar.startColumn]
    val last = week[bar.endColumn]
    Box(Modifier.offset(x = cellWidth * bar.startColumn + 1.dp, y = 25.dp + rowHeight * bar.slot)
        .width(cellWidth * (bar.endColumn - bar.startColumn + 1) - 2.dp).height(rowHeight)
        .zIndex(1f).background(palette.fill, RoundedCornerShape(4.dp)).testTag("event-${bar.event.id}")
        .clickable { onEvent(bar.event) }
        .semantics { contentDescription = "${bar.event.title}, $first through $last" },
        contentAlignment = Alignment.CenterStart) {
        Box(Modifier.matchParentSize().testTag("month-bar-${bar.event.id}-$first")
            .semantics { contentDescription = bar.event.title })
        Box(Modifier.align(Alignment.CenterStart).width(3.dp).fillMaxHeight()
            .background(palette.strip, RoundedCornerShape(4.dp)))
        BasicText(bar.event.title, Modifier.clickable { onEvent(bar.event) }
            .padding(start = 5.dp, end = 2.dp).testTag("month-event-title"),
            style = titleStyle.copy(color = palette.ink), maxLines = 1, softWrap = false)
    }
}

@Composable
private fun MonthOverflow(hiddenByDay: Map<LocalDate, Int>, week: List<LocalDate>, slots: Int,
    cellWidth: Dp, rowHeight: Dp, onDate: (LocalDate) -> Unit) {
    val accent = SuiteColors.current().Accent
    week.forEachIndexed { column, date ->
        val hidden = hiddenByDay.getValue(date)
        if (hidden > 0) BasicText("+$hidden",
            Modifier.offset(x = cellWidth * column + 2.dp, y = 25.dp + rowHeight * (slots - 1))
                .width(cellWidth - 4.dp).height(rowHeight).zIndex(2f)
                .testTag("overflow-$date").clickable { onDate(date) },
            style = TextStyle(color = accent, fontSize = 10.sp), maxLines = 1, softWrap = false)
    }
}
