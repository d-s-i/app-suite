package app.local.music

import android.app.Activity
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class MusicLibrary(val tracks: List<Track>, val loaded: Boolean, val chooseFolder: (() -> Unit)?)

@Composable
internal fun rememberMusicLibrary(resolver: ContentResolver, refresh: Int, report: (String?) -> Unit): MusicLibrary {
    var folder by remember(resolver) { mutableStateOf(restoredMusicFolder(resolver)) }
    var tracks by remember { mutableStateOf(emptyList<Track>()) }
    var loaded by remember { mutableStateOf(false) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val choice = acceptFolder(result.resultCode, result.data?.data) { uri ->
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        when (choice) {
            FolderChoice.Cancelled -> Unit
            is FolderChoice.Rejected -> report(choice.message)
            is FolderChoice.Accepted -> {
                report(null)
                folder = choice.uri
            }
        }
    }
    LoadMusicFolder(resolver, folder, refresh, onLoaded = {
        tracks = it
        loaded = true
    }, onFailure = {
        folder = null
        report(it)
    })
    val chooseFolder: (() -> Unit)? = if (folder == null) ({ open.launch(musicFolderPicker()) }) else null
    return MusicLibrary(tracks, loaded, chooseFolder)
}

@Composable
private fun LoadMusicFolder(resolver: ContentResolver, folder: Uri?, refresh: Int,
    onLoaded: (List<Track>) -> Unit, onFailure: (String) -> Unit) {
    LaunchedEffect(folder, refresh) {
        if (folder == null) return@LaunchedEffect
        try {
            onLoaded(withContext(Dispatchers.IO) { readMusicFolder(resolver, folder) })
        } catch (_: SecurityException) {
            onFailure("Accès au dossier refusé.")
        } catch (_: IllegalArgumentException) {
            onFailure("Dossier Music inaccessible.")
        }
    }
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
