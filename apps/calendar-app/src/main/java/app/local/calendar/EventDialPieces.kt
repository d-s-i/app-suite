package app.local.calendar

import app.suite.design.SuiteColors
import app.suite.design.SuitePalette
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private fun headerColor(selected: Boolean, colors: SuitePalette) = if (selected) colors.Accent else colors.Muted
private fun tileBackground(selected: Boolean, colors: SuitePalette) = if (selected) colors.Accent else Color.Transparent
private fun tileTextColor(selected: Boolean, colors: SuitePalette) = if (selected) colors.OnAccent else colors.Ink
private fun hourFontSize(number: Int): TextUnit = if (number <= 12) 17.sp else 14.sp
private fun hourRadius(number: Int, diameter: Float): Float = diameter * if (number <= 12) 0.4f else 0.26f
private fun dialFaceTag(page: DialPage) = if (page == DialPage.Hours) "hour-dial" else "minute-dial"

@Composable
internal fun DialHeader(hour: Int, minutes: String, page: DialPage,
    onHours: () -> Unit, onMinutes: () -> Unit) {
    val colors = SuiteColors.current()
    Row(Modifier.padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(String.format(Locale.ROOT, "%02d", hour),
            Modifier.clickable(onClick = onHours).testTag("time-header-hour"),
            style = TextStyle(color = headerColor(page == DialPage.Hours, colors), fontSize = 32.sp))
        BasicText(":", style = TextStyle(color = colors.Accent, fontSize = 32.sp))
        BasicText(minutes.ifEmpty { "––" },
            Modifier.clickable(onClick = onMinutes).testTag("time-header-minute"),
            style = TextStyle(color = headerColor(page == DialPage.Minutes, colors), fontSize = 32.sp))
    }
}

@Composable
internal fun DialFace(page: DialPage, hour: Int, minutes: String,
    onHour: (Int) -> Unit, onMinute: (Int) -> Unit) {
    val colors = SuiteColors.current()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val diameter = minOf(maxWidth, 300.dp)
        val target = diameter.value * 40f / 300f
        Box(Modifier.size(diameter).background(colors.Soft, CircleShape).testTag(dialFaceTag(page))) {
            if (page == DialPage.Hours) HourChoices(diameter, target, hour, onHour)
            else MinuteChoices(diameter, target, minutes, onMinute)
        }
    }
}

@Composable
private fun HourChoices(diameter: Dp, target: Float, hour: Int, onSelect: (Int) -> Unit) {
    for (number in 1..24) HourChoice(number, diameter, target, hour, onSelect)
}

@Composable
private fun HourChoice(number: Int, diameter: Dp, target: Float, hour: Int, onSelect: (Int) -> Unit) {
    val colors = SuiteColors.current()
    val (x, y) = dialPosition(number % 12, hourRadius(number, diameter.value), diameter.value, target)
    val selected = hour == number % 24
    Box(Modifier.offset(x = x.dp, y = y.dp).size(target.dp)
        .background(tileBackground(selected, colors), CircleShape)
        .clickable { onSelect(number % 24) }
        .testTag("hour-dial-$number")
        .semantics { contentDescription = "$number hours" }, contentAlignment = Alignment.Center) {
        BasicText(number.toString(), style = TextStyle(color = tileTextColor(selected, colors),
            fontSize = hourFontSize(number)))
    }
}

@Composable
private fun MinuteChoices(diameter: Dp, target: Float, minutes: String, onSelect: (Int) -> Unit) {
    for (minute in 0..55 step 5) MinuteChoice(minute, diameter, target, minutes, onSelect)
}

@Composable
private fun MinuteChoice(minute: Int, diameter: Dp, target: Float, minutes: String, onSelect: (Int) -> Unit) {
    val colors = SuiteColors.current()
    val (x, y) = dialPosition(minute / 5, diameter.value * 0.4f, diameter.value, target)
    val selected = minute == minutes.toIntOrNull()
    Box(Modifier.offset(x = x.dp, y = y.dp).size(target.dp)
        .background(tileBackground(selected, colors), CircleShape)
        .clickable { onSelect(minute) }
        .testTag("minute-dial-$minute")
        .semantics { contentDescription = "$minute minutes" }, contentAlignment = Alignment.Center) {
        BasicText(String.format(Locale.ROOT, "%02d", minute),
            style = TextStyle(color = tileTextColor(selected, colors), fontSize = 16.sp))
    }
}

@Composable
internal fun MinuteEntry(minutes: String, onChange: (String) -> Unit) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically) {
        BasicText("Minutes", Modifier.padding(end = 12.dp), style = TextStyle(color = colors.Ink, fontSize = 16.sp))
        BasicTextField(minutes, { value -> if (minuteInputAllowed(value)) onChange(value) },
            Modifier.width(50.dp).height(44.dp).border(1.dp, colors.Line, RoundedCornerShape(6.dp))
                .padding(vertical = 10.dp).testTag("minute-input"),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(color = colors.Ink, fontSize = 17.sp, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(colors.Ink),
            singleLine = true)
    }
}

@Composable
internal fun MinuteQuickChoices(onSelect: (String) -> Unit) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        for (minute in listOf(0, 15, 30, 45)) {
            val text = String.format(Locale.ROOT, "%02d", minute)
            BasicText(text, Modifier.clickable { onSelect(text) }.padding(9.dp).testTag("minute-quick-$minute"),
                style = TextStyle(color = colors.Accent, fontSize = 14.sp))
        }
    }
}

@Composable
internal fun DialFooter(minutes: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically) {
        BasicText("Cancel", Modifier.clickable(onClick = onDismiss).padding(12.dp).testTag("time-dial-cancel"),
            style = TextStyle(color = colors.Muted, fontSize = 16.sp))
        BasicText("OK", Modifier.clickable(enabled = minutes.isNotEmpty(), onClick = onConfirm)
            .padding(12.dp).testTag("time-dial-confirm"),
            style = TextStyle(color = colors.Accent, fontSize = 16.sp))
    }
}
