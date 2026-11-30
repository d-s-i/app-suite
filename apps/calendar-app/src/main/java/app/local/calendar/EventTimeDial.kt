package app.local.calendar

import app.suite.design.SuiteColors
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.time.LocalTime
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal enum class DialPage { Hours, Minutes }

internal fun minuteInputAllowed(value: String): Boolean =
    value.length <= 2 && value.all(Char::isDigit) && (value.toIntOrNull() ?: 0) <= 59

internal fun dialPosition(index: Int, radius: Float, diameter: Float, target: Float): Pair<Float, Float> {
    val angle = (index * 30.0 - 90.0) * PI / 180.0
    val middle = diameter / 2f
    return (middle + radius * cos(angle).toFloat() - target / 2f) to
        (middle + radius * sin(angle).toFloat() - target / 2f)
}

/** Hours share a 1–24 face; choosing one advances to the minute face. 24 stores midnight (00). */
@Composable
internal fun EventTimeDial(initial: LocalTime, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    val colors = SuiteColors.current()
    var hour by remember(initial) { mutableIntStateOf(initial.hour) }
    var minutes by remember(initial) { mutableStateOf(String.format(Locale.ROOT, "%02d", initial.minute)) }
    var page by remember(initial) { mutableStateOf(DialPage.Hours) }
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().background(colors.Background, RoundedCornerShape(16.dp))
            .padding(16.dp).testTag("event-time-dial"), horizontalAlignment = Alignment.CenterHorizontally) {
            DialHeader(hour, minutes, page, onHours = { page = DialPage.Hours }, onMinutes = { page = DialPage.Minutes })
            DialFace(page, hour, minutes,
                onHour = { hour = it; page = DialPage.Minutes },
                onMinute = { minutes = String.format(Locale.ROOT, "%02d", it) })
            if (page == DialPage.Minutes) {
                MinuteEntry(minutes) { minutes = it }
                MinuteQuickChoices { minutes = it }
            }
            DialFooter(minutes, onDismiss) { onConfirm(LocalTime.of(hour, minutes.toInt())) }
        }
    }
}
