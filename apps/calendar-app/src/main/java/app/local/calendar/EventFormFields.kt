package app.local.calendar

import android.content.res.ColorStateList
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.suite.design.SuiteColors
import app.suite.design.SuiteTextAction
import java.time.LocalDate

/** Shared within Calendar's own editor and details; no event behavior enters :design. */
@Composable
internal fun FormIcon(resource: Int, tag: String) {
    val CalendarColors = SuiteColors.current()
    Box(Modifier.width(40.dp).height(if (tag == "event-description-icon") 70.dp else 48.dp).testTag(tag),
        contentAlignment = Alignment.CenterStart) {
        AndroidView(factory = { context ->
            ImageView(context).apply {
                setImageResource(resource)
                scaleType = ImageView.ScaleType.FIT_CENTER
                imageTintList = ColorStateList.valueOf(CalendarColors.Muted.toArgb())
            }
        }, modifier = Modifier.size(24.dp))
    }
}

@Composable
internal fun EventField(label: String, value: String, onChange: (String) -> Unit, tag: String,
    modifier: Modifier = Modifier, emphasized: Boolean = false, display: ((String) -> String)? = null, onTap: (() -> Unit)? = null) {
    val colors = SuiteColors.current()
    val presentation = eventFieldPresentation(tag, emphasized, display != null, value)
    Column(modifier) {
        FieldLabel(label, presentation.showLabel, colors.Muted)
        BasicTextField(value, onChange,
            fieldSize(emphasized, presentation.minHeight).then(fieldTapModifier(onTap)).testTag(tag)
                .padding(vertical = presentation.verticalPadding, horizontal = presentation.horizontalPadding)
                .then(fieldSemantics(label, onTap)),
            textStyle = TextStyle(color = colors.Ink, fontSize = presentation.fontSize,
                textAlign = fieldTextAlign(presentation.timeAction)),
            cursorBrush = SolidColor(colors.Ink),
            visualTransformation = fieldTransformation(display),
            singleLine = presentation.singleLine,
            decorationBox = { inner -> FieldDecoration(label, presentation.showHint,
                presentation.hintSize, presentation.timeAction, colors.Muted, inner) })
        FieldDivider(presentation.showDivider)
    }
}

@Composable
private fun FieldLabel(label: String, show: Boolean, muted: Color) {
    if (show) BasicText(label, Modifier.padding(top = 10.dp, bottom = 3.dp),
        style = TextStyle(color = muted, fontSize = 12.sp))
}

@Composable
private fun FieldDivider(show: Boolean) {
    if (show) EventDivider()
}

private fun fieldSize(emphasized: Boolean, minHeight: androidx.compose.ui.unit.Dp): Modifier =
    if (emphasized) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().heightIn(min = minHeight)

private fun fieldTapModifier(onTap: (() -> Unit)?): Modifier =
    onTap?.let { Modifier.pickerGesture(it) } ?: Modifier

private fun Modifier.pickerGesture(onTap: () -> Unit): Modifier = pointerInput(onTap) {
    awaitEachGesture {
        // Intercept before the editable field consumes the touch. Accessibility SetText
        // still works; a physical tap opens the real date picker or the 24-hour dial.
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).consume()
        if (waitForUpOrCancellation(pass = PointerEventPass.Initial) != null) onTap()
    }
}

private fun fieldSemantics(label: String, onTap: (() -> Unit)?): Modifier = Modifier.semantics {
    contentDescription = label
    if (onTap != null) onClick(label = "Choose $label") { onTap(); true }
}

private fun fieldTextAlign(timeAction: Boolean): TextAlign = if (timeAction) TextAlign.End else TextAlign.Start
private fun fieldTransformation(display: ((String) -> String)?): VisualTransformation =
    if (display == null) VisualTransformation.None else ReadableValue(display)
private fun fieldContentAlignment(timeAction: Boolean): Alignment =
    if (timeAction) Alignment.CenterEnd else Alignment.CenterStart

@Composable
private fun FieldDecoration(label: String, showHint: Boolean, hintSize: TextUnit,
    timeAction: Boolean, muted: Color, inner: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = fieldContentAlignment(timeAction)) {
        if (showHint) BasicText(label, style = TextStyle(color = muted, fontSize = hintSize))
        inner()
    }
}

internal class ReadableValue(private val format: (String) -> String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val shown = format(original)
        if (original.isEmpty() || original == shown) return TransformedText(text, OffsetMapping.Identity)
        val map = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                (offset.coerceIn(0, original.length) * shown.length / original.length).coerceIn(0, shown.length)
            override fun transformedToOriginal(offset: Int): Int =
                (offset.coerceIn(0, shown.length) * original.length / shown.length).coerceIn(0, original.length)
        }
        return TransformedText(AnnotatedString(shown), map)
    }
}

@Composable
internal fun EventDateTimeRow(label: String, date: String, onDate: (String) -> Unit, dateTag: String,
    onPickDate: () -> Unit, time: String?, onTime: (String) -> Unit,
    timeTag: String, onPickTime: () -> Unit, locale: java.util.Locale, today: LocalDate) {
    Row(Modifier.fillMaxWidth().padding(start = 40.dp), verticalAlignment = Alignment.Top) {
        EventField("$label date", date, onDate, dateTag, Modifier.weight(1f),
            display = { eventEditorDateLabel(it, locale, today, compact = time != null) }, onTap = onPickDate)
        OptionalEventTime(label, time, onTime, timeTag, onPickTime, locale)
    }
    EndRowDivider(label)
}

@Composable
private fun OptionalEventTime(label: String, time: String?, onTime: (String) -> Unit,
    timeTag: String, onPickTime: () -> Unit, locale: java.util.Locale) {
    if (time != null) {
        Spacer(Modifier.width(6.dp))
        EventField("$label time", time, onTime, timeTag, Modifier.width(72.dp),
            display = { eventTimeLabel(it, locale, true) }, onTap = onPickTime)
    }
}

@Composable
private fun EndRowDivider(label: String) {
    if (label == "End") EventDivider()
}

@Composable
internal fun EventDivider() {
    val CalendarColors = SuiteColors.current()
    Box(Modifier.fillMaxWidth().height(1.dp).background(CalendarColors.Line))
}

@Composable
internal fun EventButton(label: String, tag: String, action: () -> Unit) {
    if (tag == "event-close") {
        BasicText(label, Modifier.padding(end = 8.dp).clickable(onClick = action).padding(10.dp).testTag(tag),
            style = TextStyle(color = SuiteColors.current().Accent, fontSize = 17.sp))
    } else {
        SuiteTextAction(label, action, Modifier.testTag(tag), emphasized = tag == "event-save")
    }
}
