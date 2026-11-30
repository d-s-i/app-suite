package app.local.calendar

import app.suite.design.SuiteColors
import app.suite.design.SuiteIcons
import app.suite.design.SuiteIconButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

internal fun handleDetailsEdit(event: CalendarEvent, onEdit: (EditScope) -> Unit, onChooseScope: () -> Unit) {
    if (event.recurrence == null) onEdit(EditScope.WholeSeries) else onChooseScope()
}

internal fun deleteScopeFor(event: CalendarEvent, scope: DeleteScope?): DeleteScope? =
    scope ?: if (event.recurrence == null) DeleteScope.WholeSeries else null

internal fun attemptDetailsDelete(event: CalendarEvent, scope: DeleteScope?,
    onDelete: (CalendarEvent, DeleteScope) -> Boolean, onError: (String) -> Unit) {
    val chosen = deleteScopeFor(event, scope)
    if (chosen == null) onError("Choose which occurrence to delete")
    else if (!onDelete(event, chosen)) onError("Could not delete event. Please retry.")
}

@Composable
private fun DetailsIconAction(resource: Int, label: String, tag: String, onClick: () -> Unit) {
    SuiteIconButton(resource, label, onClick, Modifier.testTag(tag))
}

@Composable
internal fun DetailsActions(deleting: Boolean, onClose: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        DetailsIconAction(SuiteIcons.Back, "Back", "details-back", onClose)
        Spacer(Modifier.weight(1f))
        DetailsIconAction(SuiteIcons.Edit, "Edit", "details-edit", onEdit)
        if (!deleting) DetailsIconAction(SuiteIcons.Delete, "Delete", "details-delete", onDelete)
    }
}

@Composable
internal fun EditScopePrompt(show: Boolean, onEdit: (EditScope) -> Unit, onCancel: () -> Unit) {
    if (show) Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        BasicText("Edit recurring event", Modifier.testTag("details-edit-question"),
            style = TextStyle(color = SuiteColors.current().Ink))
        EventButton("This occurrence", "details-edit-occurrence", { onEdit(EditScope.ThisOccurrence) })
        EventButton("This and future", "details-edit-future", { onEdit(EditScope.ThisAndFuture) })
        EventButton("Entire series", "details-edit-series", { onEdit(EditScope.WholeSeries) })
        EventButton("Cancel", "details-edit-cancel", onCancel)
    }
}

@Composable
internal fun DetailsDeletePrompt(show: Boolean, recurring: Boolean, scope: DeleteScope?, error: String,
    onChoose: (DeleteScope) -> Unit, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val colors = SuiteColors.current()
    if (show) Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        BasicText("Delete event?", Modifier.testTag("details-delete-question"), style = TextStyle(color = colors.Ink))
        DeleteChoices(recurring, scope, onChoose)
        EventButton("Confirm delete", "details-delete-confirm", onConfirm)
        EventButton("Cancel", "details-delete-cancel", onCancel)
        DeleteError(error)
    }
}

@Composable
private fun DeleteChoices(recurring: Boolean, scope: DeleteScope?, onChoose: (DeleteScope) -> Unit) {
    if (recurring) Column {
        DeleteChoice("This occurrence", "details-delete-occurrence", scope == DeleteScope.ThisOccurrence) {
            onChoose(DeleteScope.ThisOccurrence)
        }
        DeleteChoice("Entire series", "details-delete-series", scope == DeleteScope.WholeSeries) {
            onChoose(DeleteScope.WholeSeries)
        }
    }
}

@Composable
private fun DeleteChoice(label: String, tag: String, selected: Boolean, onSelect: () -> Unit) {
    val colors = SuiteColors.current()
    BasicText(label, Modifier.clickable(onClick = onSelect).padding(10.dp).testTag(tag),
        style = TextStyle(color = if (selected) colors.Accent else colors.Ink))
}

@Composable
private fun DeleteError(error: String) {
    if (error.isNotEmpty()) BasicText(error, Modifier.testTag("details-delete-error"),
        style = TextStyle(color = SuiteColors.current().Error))
}
