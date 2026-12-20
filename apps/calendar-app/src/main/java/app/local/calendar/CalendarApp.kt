package app.local.calendar

import app.suite.design.SuiteColors
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.time.ZoneId
import kotlin.math.abs

enum class CalendarView { Month, Week, Day }

@Composable
fun CalendarApp(environment: CalendarEnvironment, testStore: LocalEvents? = null) = CalendarApp(environment, testStore, null)

@Composable
internal fun CalendarApp(environment: CalendarEnvironment, testStore: LocalEvents?, picker: CalendarDocumentPicker?,
    eventStore: CalendarEventStore? = null, reminderResume: Int = 0) {
    val context = LocalContext.current
    val store = remember(context, testStore) { testStore ?: LocalEvents(context) }
    val session = rememberCalendarSession(store, eventStore)
    val transfer = rememberCalendarTransfer(store, picker) { session.load() }
    LaunchedEffect(store) { session.load() }
    RefreshSavedReminders(store, session, reminderResume, usesLocalReminderStore(testStore, eventStore))
    CalendarContent(environment, session, transfer)
}

private fun usesLocalReminderStore(testStore: LocalEvents?, eventStore: CalendarEventStore?) =
    testStore == null && eventStore == null

@Composable
private fun RefreshSavedReminders(store: LocalEvents, session: CalendarSession, resume: Int, usesLocalStore: Boolean) {
    val context = LocalContext.current.applicationContext
    val access = LocalReminderAccess.current
    if (!reminderRefreshEnabled(session.loaded, usesLocalStore, access)) return
    LaunchedEffect(store, session.events, access, resume) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { AndroidReminders.refresh(context) }
    }
}

internal fun reminderRefreshEnabled(loaded: Boolean, usesLocalStore: Boolean, access: ReminderAccess?) =
    loaded && usesLocalStore && access != null

@Composable
private fun rememberCalendarSession(store: LocalEvents, eventStore: CalendarEventStore?): CalendarSession =
    remember(store, eventStore) { CalendarSession(eventStore ?: SqliteCalendarEventStore(store)) }

@Composable
private fun CalendarContent(environment: CalendarEnvironment, session: CalendarSession, transfer: CalendarTransferState) {
    val now = calendarNow(environment.clock)
    val today = now.toLocalDate()
    val screen = remember { CalendarScreenState(today) }
    val displayZone = environment.clock.zone
    val displayEvents = remember(session.events, screen.view, screen.month, screen.selected, displayZone) {
        val (first, last) = displayRange(screen.view, screen.month, screen.selected)
        eventsForDisplay(session.events, first, last, displayZone)
    }
    val overlay = screen.overlay()
    CalendarNavigationBack(screen, overlay)
    Box(Modifier.fillMaxSize().background(SuiteColors.current().Background)
        .windowInsetsPadding(WindowInsets.safeDrawing).testTag("calendar-app")) {
        Column(Modifier.fillMaxSize().testTag("view-${screen.view.name}")) {
            CalendarToolbar(screen, session, today, environment.locale)
            if (session.canDisplayEvents) {
                CalendarViewport(screen, now, environment, displayEvents, Modifier.weight(1f)) { screen.details = it }
            }
        }
        CalendarStorageError(session)
        CalendarEditorSheet(overlay, screen, session, environment, today, displayZone)
        CalendarDetailsSheet(overlay, screen, session, displayZone, environment.locale, environment.is24Hour)
        CalendarDrawer(overlay, screen, transfer)
        CalendarTransferDialog(transfer)
    }
}

@Composable
private fun CalendarNavigationBack(screen: CalendarScreenState, overlay: CalendarOverlay) {
    BackHandler(enabled = overlay != CalendarOverlay.Editor && screen.canGoBack()) { screen.back() }
}

internal fun pagingDirectionForSwipe(distance: Float, threshold: Float): Int? =
    if (abs(distance) > threshold) if (distance < 0) 1 else -1 else null

internal fun Modifier.horizontalPaging(key: Any, onPage: (Int) -> Unit): Modifier = pointerInput(key) {
    var distance = 0f
    detectHorizontalDragGestures(
        onDragStart = { distance = 0f },
        onDragCancel = { distance = 0f },
        onDragEnd = { pagingDirectionForSwipe(distance, 48.dp.toPx())?.let(onPage) },
        onHorizontalDrag = { change, amount -> change.consume(); distance += amount },
    )
}
