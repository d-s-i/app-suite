package app.local.music

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException

internal data class MusicLibrary(val tracks: List<Track>, val loaded: Boolean, val chooseFolder: (() -> Unit)?,
    val message: String?)

@Composable
internal fun rememberMusicLibrary(resolver: ContentResolver, refresh: Int, report: (String?) -> Unit): MusicLibrary {
    val context = LocalContext.current.applicationContext
    var folder by remember(resolver) { mutableStateOf(restoredMusicFolder(resolver)) }
    val authorized = remember(resolver, folder, refresh) { folder?.takeIf { it == restoredMusicFolder(resolver) } }
    var tracks by remember(authorized) { mutableStateOf(emptyList<Track>()) }
    var loaded by remember(authorized) { mutableStateOf(false) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    val open = rememberMusicFolderPicker(resolver, report) { uri ->
        scanMessage = null
        folder = uri
    }
    LaunchedEffect(resolver, authorized, refresh) {
        val tree = authorized
        if (tree == null) {
            if (folder != null) scanMessage = "Accès au dossier refusé."
            folder = null
            return@LaunchedEffect
        }
        loadMusicLibrary(context, resolver, tree, onCache = { cached ->
            cachedTracksBeforeLoad(cached, loaded, tree)?.let {
                tracks = it
                loaded = true
            }
        }, onLoaded = { indexed ->
            tracks = indexed.map { it.toTrack(tree) }
            loaded = true
            scanMessage = null
        }, onDenied = {
            tracks = emptyList()
            loaded = false
            scanMessage = "Accès au dossier refusé."
            folder = null
        }, onError = { scanMessage = it })
    }
    val chooseFolder = if (authorized == null) open else null
    return MusicLibrary(tracks, loaded, chooseFolder, scanMessage)
}

private fun cachedTracksBeforeLoad(cached: List<IndexedTrack>, loaded: Boolean, tree: Uri): List<Track>? {
    if (loaded || cached.isEmpty()) return null
    return cached.map { it.toTrack(tree) }
}

@Composable
private fun rememberMusicFolderPicker(resolver: ContentResolver, report: (String?) -> Unit,
    onAccepted: (Uri) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val choice = acceptFolder(result.resultCode, result.data?.data) { uri ->
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        when (choice) {
            FolderChoice.Cancelled -> Unit
            is FolderChoice.Rejected -> report(choice.message)
            is FolderChoice.Accepted -> {
                report(null)
                onAccepted(choice.uri)
            }
        }
    }
    return { launcher.launch(musicFolderPicker()) }
}

private suspend fun loadMusicLibrary(context: Context, resolver: ContentResolver, tree: Uri,
    onCache: (List<IndexedTrack>) -> Unit, onLoaded: (List<IndexedTrack>) -> Unit,
    onDenied: () -> Unit, onError: (String) -> Unit) {
    try {
        val previous = withContext(Dispatchers.IO) { readMusicIndex(context) }
        onCache(previous)
        onLoaded(refreshMusicIndex(context, resolver, tree, previous))
    } catch (_: SecurityException) {
        onDenied()
    } catch (_: IOException) {
        onError("Impossible d’actualiser le dossier Music.")
    } catch (_: IllegalArgumentException) {
        onError("Dossier Music inaccessible.")
    }
}

private fun readMusicIndex(context: Context): List<IndexedTrack> = try {
    MusicIndexStore(context).use { it.read() }
} catch (_: SQLiteException) {
    emptyList()
}

private suspend fun refreshMusicIndex(context: Context, resolver: ContentResolver, tree: Uri,
    previous: List<IndexedTrack>): List<IndexedTrack> = withContext(Dispatchers.IO) {
    val documents = listMusicDocuments(resolver, tree)
    val updated = reconcileMusicIndex(documents, previous, readAddedAt = { document ->
        ensureActive()
        document.readAndroidAddedAt(context, resolver, tree)
    }, readTags = { document ->
        ensureActive()
        document.readTags(resolver, tree)
    })
    ensureActive()
    if (updated != previous) {
        try { MusicIndexStore(context).use { it.replace(updated) } }
        catch (_: SQLiteException) { /* The folder is usable even if the cache cannot be saved. */ }
    }
    updated
}

private fun restoredMusicFolder(resolver: ContentResolver): Uri? =
    resolver.persistedUriPermissions.firstOrNull { it.isReadPermission && isMusicFolder(it.uri) }?.uri

private fun musicFolderPicker(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
    putExtra(DocumentsContract.EXTRA_INITIAL_URI,
        DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Music"))
}

internal sealed interface FolderChoice {
    data object Cancelled : FolderChoice
    data class Accepted(val uri: Uri) : FolderChoice
    data class Rejected(val message: String) : FolderChoice
}

internal fun acceptFolder(resultCode: Int, uri: Uri?, persistReadAccess: (Uri) -> Unit): FolderChoice {
    if (resultCode != Activity.RESULT_OK || uri == null) return FolderChoice.Cancelled
    if (!isMusicFolder(uri)) return FolderChoice.Rejected("Choisis le dossier Music de l’appareil.")
    return try {
        persistReadAccess(uri)
        FolderChoice.Accepted(uri)
    } catch (_: SecurityException) {
        FolderChoice.Rejected("Accès au dossier refusé.")
    }
}
