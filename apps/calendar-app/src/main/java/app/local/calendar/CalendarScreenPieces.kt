package app.local.calendar

import app.suite.design.SuiteColors
import app.suite.design.SuiteIcons
import app.suite.design.SuiteIconButton
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.headlineNorm
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

internal fun editorZone(editing: CalendarEvent?, displayZone: ZoneId): String =
    editing?.originZone?.takeIf { editing.time != null } ?: displayZone.id
internal fun currentDetails(visible: CalendarEvent?, selected: CalendarEvent?): CalendarEvent =
    visible ?: requireNotNull(selected)
internal fun drawerColor(selected: Boolean, active: Color, inactive: Color): Color =
    if (selected) active else inactive

@Composable
internal fun CalendarToolbar(screen: CalendarScreenState, session: CalendarSession, today: LocalDate, locale: Locale) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        SuiteIconButton(SuiteIcons.Menu, "Calendar views", { screen.drawer = true }, Modifier.testTag("open-drawer"))
        BasicText(monthTitle(screen.month, today, locale),
            Modifier.weight(1f).padding(start = 12.dp).testTag("month-title").semantics { heading() },
            style = ProtonTheme.typography.headlineNorm)
        Box(Modifier.size(48.dp).testTag("today").semantics { contentDescription = "Today" }
            .clickable { screen.goToday(today) }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(25.dp).drawBehind {
                drawRoundRect(colors.Ink, cornerRadius = CornerRadius(5.dp.toPx()), style = Stroke(1.5.dp.toPx()))
            }, contentAlignment = Alignment.Center) {
                BasicText(today.dayOfMonth.toString(),
                    style = TextStyle(color = colors.Ink, fontSize = 12.sp, fontWeight = FontWeight.Medium))
            }
        }
        if (!session.storageError) {
            SuiteIconButton(SuiteIcons.Add, "New event", { session.beginCreation(screen) },
                Modifier.testTag("create-event"), accentIcon = true, iconModifier = Modifier.testTag("create-event-icon"))
        }
    }
}

@Composable
internal fun CalendarViewport(screen: CalendarScreenState, now: ZonedDateTime, environment: CalendarEnvironment,
    events: List<CalendarEvent>, modifier: Modifier, onEvent: (CalendarEvent) -> Unit) {
    val today = now.toLocalDate()
    if (screen.view == CalendarView.Month) {
        MonthGrid(screen.month, today, environment.locale, modifier.horizontalPaging(screen.month, screen::pageMonth),
            screen::chooseDate, events, onEvent)
    } else {
        TimedCalendar(screen.view, screen.selected, now, environment,
            onDayHeader = screen::chooseDate, onPeriod = screen::pageTimed, todayRequest = screen.todayRequest,
            modifier = modifier, events = events, onEvent = onEvent)
    }
}

@Composable
internal fun BoxScope.CalendarStorageError(session: CalendarSession) {
    if (session.storageError) BasicText("Calendar data could not be read. Existing data was not changed.",
        Modifier.align(Alignment.BottomCenter).background(SuiteColors.current().Background).testTag("storage-error"))
}

@Composable
internal fun CalendarEditorSheet(overlay: CalendarOverlay, screen: CalendarScreenState, session: CalendarSession,
    environment: CalendarEnvironment, today: LocalDate, displayZone: ZoneId) {
    if (overlay == CalendarOverlay.Editor) EventEditor(creationDate(screen.view, screen.selected, screen.month, today),
        editorZone(screen.editingEvent, displayZone), locale = environment.locale, today = today,
        onCancel = screen::cancelEditor,
        requiresReset = { session.needsReset(screen, it) },
        onSave = { event, confirmed -> session.save(event, screen, displayZone, confirmed) },
        existing = screen.editingEvent)
}

@Composable
internal fun CalendarDetailsSheet(overlay: CalendarOverlay, screen: CalendarScreenState, session: CalendarSession,
    displayZone: ZoneId, locale: Locale, is24Hour: Boolean) {
    if (overlay != CalendarOverlay.Details) return
    val selected = requireNotNull(screen.details)
    EventDetails(currentDetails(detailsForDisplay(session.events, selected, displayZone), selected), locale = locale, is24Hour = is24Hour,
        onClose = { screen.details = null }, onEdit = { screen.openEdit(it, session.events) },
        onDelete = { event, scope -> session.delete(event, scope, screen) })
}

@Composable
internal fun CalendarDrawer(overlay: CalendarOverlay, screen: CalendarScreenState, transfer: CalendarTransferState) {
    val colors = SuiteColors.current()
    if (overlay == CalendarOverlay.Drawer) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)).testTag("drawer-scrim")
            .clickable { screen.drawer = false })
        Column(Modifier.fillMaxHeight().width(280.dp).background(colors.Background).padding(20.dp).testTag("view-drawer")) {
            BasicText("Calendar", Modifier.padding(vertical = 24.dp), style = ProtonTheme.typography.headlineNorm)
            CalendarView.entries.forEach { item ->
                val selected = screen.view == item
                BasicText(item.name, Modifier.fillMaxWidth()
                    .background(drawerColor(selected, colors.Soft, Color.Transparent))
                    .clickable { screen.changeView(item) }.padding(18.dp).testTag("choose-${item.name}"),
                    style = TextStyle(fontSize = 16.sp, color = drawerColor(selected, colors.Accent, colors.Ink)))
            }
            EventButton("Export Calendar data", "transfer-export") { screen.drawer = false; transfer.export() }
            EventButton("Import Calendar data", "transfer-import") { screen.drawer = false; transfer.selectImport() }
        }
    }
}
