package app.local.calendar

import app.suite.design.SuiteColors
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

internal enum class DeleteScope { ThisOccurrence, WholeSeries }

@Composable
internal fun EventDetails(event: CalendarEvent, locale: java.util.Locale, is24Hour: Boolean,
    onClose: () -> Unit, onEdit: (EditScope) -> Unit = {},
    onDelete: (CalendarEvent, DeleteScope) -> Boolean = { _, _ -> false }) {
    val CalendarColors = SuiteColors.current()
    var deleting by remember(event.id, event.date) { mutableStateOf(false) }
    var choosingEditScope by remember(event.id, event.nominalDate) { mutableStateOf(false) }
    var scope by remember(event.id, event.date) { mutableStateOf<DeleteScope?>(null) }
    var deleteError by remember(event.id, event.date) { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(CalendarColors.Background).testTag("event-details")) {
        DetailsActions(deleting, onClose, onEdit = {
            handleDetailsEdit(event, onEdit) { choosingEditScope = true }
        }, onDelete = { deleting = true })
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)) {
            DetailsSummary(event, locale, is24Hour)
            DetailsDescription(event.description)
        }
        EditScopePrompt(choosingEditScope, onEdit, onCancel = { choosingEditScope = false })
        DetailsDeletePrompt(deleting, event.recurrence != null, scope, deleteError,
            onChoose = { scope = it },
            onConfirm = { attemptDetailsDelete(event, scope, onDelete) { deleteError = it } },
            onCancel = { deleting = false; scope = null; deleteError = "" })
    }
}
