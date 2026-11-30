package app.local.calendar

import app.suite.design.SuiteColors
import app.suite.design.SuiteIcons
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.util.Locale
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.defaultNorm
import me.proton.core.compose.theme.headlineNorm

/** Proton-informed event-info/description presentation; private-local GPL notice remains in THIRD_PARTY_PROTON_RENDERING.md. */
internal fun recurrenceSummary(rule: RecurrenceRule): String =
    if (rule.count == null && rule.until == null) rule.label() else "${rule.label()}; ${rule.endingLabel()}"

@Composable
internal fun DetailsSummary(event: CalendarEvent, locale: Locale, is24Hour: Boolean) {
    val colors = SuiteColors.current()
    // Proton's event-info bar spans the summary, date, time and recurrence as one block.
    Box(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 20.dp)) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp)) {
            BasicText(event.title, Modifier.testTag("details-title"), style = ProtonTheme.typography.headlineNorm)
            Spacer(Modifier.height(8.dp))
            BasicText(eventDetailsDate(event, locale), Modifier.testTag("details-date"), style = ProtonTheme.typography.defaultNorm)
            Spacer(Modifier.height(4.dp))
            BasicText(eventDetailsTime(event, locale, is24Hour), Modifier.testTag("details-time"), style = ProtonTheme.typography.defaultNorm)
            event.recurrence?.let { rule ->
                Spacer(Modifier.height(4.dp))
                BasicText(recurrenceSummary(rule), Modifier.testTag("details-recurrence"),
                    style = ProtonTheme.typography.defaultNorm.copy(color = colors.Muted))
            }
        }
        Canvas(Modifier.matchParentSize()) { drawRect(colors.Accent, size = Size(4.dp.toPx(), size.height)) }
    }
}

@Composable
internal fun DetailsDescription(description: String) {
    if (description.isNotBlank()) {
        EventDivider()
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            FormIcon(SuiteIcons.Description, "details-description-icon")
            BasicText(description, Modifier.weight(1f).testTag("details-description"),
                style = ProtonTheme.typography.defaultNorm)
        }
    }
}
