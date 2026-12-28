package app.local.music

import android.app.Activity
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val AUDIOBOOK_ACCESS_DENIED = "Accès au dossier Audiobooks refusé."

private fun authorizeAudiobookRoot(uri: Uri, resolver: ContentResolver, catalog: AudiobookCatalog): String? {
    if (!isAudiobooksRoot(uri)) return "Choisis le dossier Audiobooks/ de l’appareil."
    return try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        catalog.rememberRoot(uri)
        null
    } catch (_: SecurityException) {
        AUDIOBOOK_ACCESS_DENIED
    }
}

private suspend fun refreshAudiobookScan(catalog: AudiobookCatalog, root: Uri): Result<List<AudiobookBook>> = try {
    val scan = withContext(Dispatchers.IO) { catalog.scanLibrary(root, catalog.all()) }
    catalog.saveLibraryScan(root, scan)
    Result.success(catalog.all())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (failure: Exception) {
    Result.failure(failure)
}

internal fun scanFailureMessage(failure: Throwable): String =
    if (failure is SecurityException) AUDIOBOOK_ACCESS_DENIED else "Impossible d’actualiser le dossier Audiobooks."

internal data class AudiobookLibraryState(val books: List<AudiobookBook>, val scanning: Boolean,
    val message: String?, val chooseRoot: () -> Unit)

@Composable
internal fun rememberAudiobookLibrary(contentResolver: ContentResolver, catalog: AudiobookCatalog,
    visible: Boolean, libraryRefresh: Int): AudiobookLibraryState {
    var books by remember(catalog) { mutableStateOf(catalog.all()) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var scanRevision by remember { mutableIntStateOf(0) }
    val rootPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            val problem = authorizeAudiobookRoot(uri, contentResolver, catalog)
            scanMessage = problem
            if (problem == null) scanRevision++
        }
    }
    LaunchedEffect(visible, libraryRefresh, scanRevision) {
        if (!visible) return@LaunchedEffect
        val root = catalog.rootUri
        books = catalog.all()
        if (root == null) return@LaunchedEffect
        scanning = true
        scanMessage = null
        try {
            refreshAudiobookScan(catalog, root).fold(
                onSuccess = { books = it },
                onFailure = { scanMessage = scanFailureMessage(it) },
            )
        } finally {
            scanning = false
        }
    }

    return AudiobookLibraryState(books, scanning, scanMessage) {
        val initial = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Audiobooks")
        rootPicker.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).putExtra(DocumentsContract.EXTRA_INITIAL_URI, initial))
    }
}
