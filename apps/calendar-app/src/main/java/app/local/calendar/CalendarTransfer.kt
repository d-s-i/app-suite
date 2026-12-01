package app.local.calendar

import android.app.Activity
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.suite.design.SuiteColors
import androidx.compose.foundation.background
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

internal interface CalendarDocument {
    fun input(): InputStream
    fun output(): OutputStream
}

internal interface CalendarDocumentPicker {
    fun open(result: (CalendarDocument?) -> Unit)
    fun create(name: String, result: (CalendarDocument?) -> Unit)
}

private data class AndroidCalendarDocument(val resolver: ContentResolver, val uri: Uri) : CalendarDocument {
    override fun input() = requireNotNull(resolver.openInputStream(uri))
    override fun output() = requireNotNull(resolver.openOutputStream(uri, "wt"))
}

@Composable
private fun documentPicker(): CalendarDocumentPicker {
    val resolver = LocalContext.current.contentResolver
    val callback = remember { mutableStateOf<((CalendarDocument?) -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val handler = callback.value
        callback.value = null
        val uri = result.data?.data?.takeIf { result.resultCode == Activity.RESULT_OK && it.scheme == "content" }
        handler?.invoke(uri?.let { AndroidCalendarDocument(resolver, it) })
    }
    return remember(launcher) {
        object : CalendarDocumentPicker {
            private fun launch(intent: Intent, result: (CalendarDocument?) -> Unit) {
                callback.value = result
                try { launcher.launch(intent.addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_LOCAL_ONLY, true)) }
                catch (_: Exception) { callback.value = null; throw IllegalStateException("Document picker unavailable") }
            }
            override fun open(result: (CalendarDocument?) -> Unit) = launch(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"), result)
            override fun create(name: String, result: (CalendarDocument?) -> Unit) = launch(
                Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE, name), result)
        }
    }
}

internal class CalendarTransferState(
    private val store: LocalEvents,
    private val picker: CalendarDocumentPicker,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val onImport: () -> Unit,
) {
    private data class Pending(val source: CalendarDocument, val imported: List<CalendarEvent>, val recovery: List<CalendarEvent>? = null)
    private var pending by mutableStateOf<Pending?>(null)
    var message by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    fun prompt(): TransferPrompt? = transferPrompt(busy, message, pending != null, pending?.recovery != null)

    fun dismiss() { if (!busy) { pending = null; message = null } }

    private fun <T> work(error: String, block: () -> T, done: (T) -> Unit) {
        busy = true
        scope.launch {
            try { done(withContext(Dispatchers.IO) { block() }) }
            catch (e: Exception) { reportWorkFailure(e, error) }
            finally { busy = false }
        }
    }

    private fun reportWorkFailure(cause: Exception, error: String) {
        if (cause is CancellationException) throw cause
        message = error
    }

    private fun choose(error: String, launch: ((CalendarDocument?) -> Unit) -> Unit, selected: (CalendarDocument) -> Unit) {
        if (busy) return
        busy = true
        launchPicker(error, launch) { file ->
            busy = false
            file?.let(selected)
        }
    }

    private fun launchPicker(error: String, launch: ((CalendarDocument?) -> Unit) -> Unit, result: (CalendarDocument?) -> Unit) {
        try { launch(result) }
        catch (_: Exception) { busy = false; message = error }
    }

    private fun CalendarDocument.writeCopy(events: List<CalendarEvent>) {
        output().use { CalendarBackup.write(it, events) }
        check(input().use(CalendarBackup::read) == events) { "Could not verify the saved copy" }
    }

    fun export() = choose("Could not open the export picker", { picker.create("Calendar.calbackup", it) }) { file ->
        work("Could not export Calendar data", { file.writeCopy(store.all()) }) { message = "Calendar data exported" }
    }

    fun selectImport() = choose("Could not open the import picker", picker::open) { file ->
        work("This file cannot be imported", { file.input().use(CalendarBackup::read) }) { pending = Pending(file, it) }
    }

    fun saveRecovery() {
        val current = pending ?: return
        choose("Could not open the recovery copy picker", { picker.create("Calendar-recovery.calbackup", it) }) { file ->
            work("Could not preserve a recovery copy; nothing was replaced", {
                require(file != current.source)
                store.all().also { file.writeCopy(it) }
            }) { pending = current.copy(recovery = it) }
        }
    }

    fun replace() {
        if (busy) return
        pending?.let(::replaceUsingRecovery)
    }

    private fun replaceUsingRecovery(current: Pending) {
        val recovery = current.recovery ?: return
        work("Could not replace Calendar data; nothing was replaced", {
            store.replaceFromBackup(recovery, current.imported)
        }) {
            pending = null
            onImport()
            message = "Calendar data imported"
        }
    }
}

@Composable
internal fun rememberCalendarTransfer(store: LocalEvents, picker: CalendarDocumentPicker?, onImport: () -> Unit): CalendarTransferState {
    val documents = picker ?: documentPicker()
    val scope = rememberCoroutineScope()
    return remember(store, documents, scope) { CalendarTransferState(store, documents, scope, onImport) }
}

internal enum class TransferAction(val label: String, val tag: String) {
    Dismiss("OK", "transfer-dismiss"), Recover("Save recovery copy", "transfer-recovery"),
    Replace("Replace Calendar data", "transfer-replace"), Cancel("Cancel", "transfer-cancel"),
}

internal data class TransferPrompt(val text: String, val actions: List<TransferAction>)

internal fun transferPrompt(busy: Boolean, message: String?, pending: Boolean, recoveryReady: Boolean): TransferPrompt? {
    val warning = "Import will replace all existing Calendar data, not merge it."
    return when {
        busy -> TransferPrompt("Working…", emptyList())
        message != null -> TransferPrompt(message, listOf(TransferAction.Dismiss))
        recoveryReady -> TransferPrompt("Recovery copy saved. $warning", listOf(TransferAction.Replace, TransferAction.Cancel))
        pending -> TransferPrompt("$warning Save a recovery copy before replacing.", listOf(TransferAction.Recover, TransferAction.Cancel))
        else -> null
    }
}

@Composable
internal fun CalendarTransferDialog(transfer: CalendarTransferState) {
    val prompt = transfer.prompt() ?: return
    val actions = mapOf(TransferAction.Dismiss to transfer::dismiss, TransferAction.Cancel to transfer::dismiss,
        TransferAction.Recover to transfer::saveRecovery, TransferAction.Replace to transfer::replace)
    val colors = SuiteColors.current()
    Dialog(onDismissRequest = transfer::dismiss, properties = DialogProperties(dismissOnClickOutside = false)) {
        Column(Modifier.background(colors.Background).padding(20.dp).testTag("calendar-transfer-dialog"),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicText(prompt.text, Modifier.testTag("transfer-message"), style = TextStyle(color = colors.Ink))
            prompt.actions.forEach { EventButton(it.label, it.tag, actions.getValue(it)) }
        }
    }
}
