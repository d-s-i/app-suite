package app.local.audiobook

import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.suite.design.SuiteColors
import app.suite.design.SuiteTheme
import app.suite.design.SuiteTextAction
import app.suite.design.SuiteIcon
import app.suite.design.SuiteIconButton
import app.suite.design.SuiteIcons
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.headlineNorm
import me.proton.core.compose.theme.defaultNorm
import me.proton.core.compose.theme.defaultSmallNorm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import me.proton.core.presentation.R as CoreIcons

internal fun labelTypography(size: Int, headline: TextStyle, small: TextStyle, body: TextStyle): TextStyle = when (size) {
    24 -> headline
    14 -> small
    16, 18 -> body
    else -> body.copy(fontSize = size.sp)
}

private fun loadCover(context: android.content.Context, uri: String) = try {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, Uri.parse(uri))
        retriever.embeddedPicture?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    } finally { retriever.release() }
} catch (_: Exception) { null }

private fun seekBook(context: android.content.Context, catalog: BookCatalog, book: AudioBook,
    requested: Long, onLocalSave: () -> Unit) {
    val bounded = requested.coerceIn(0L, book.duration.coerceAtLeast(0))
    if (PlaybackService.activeBook.value == book.id) PlaybackService.send(context, "seek", book.id, bounded)
    else {
        catalog.save(book.copy(position = bounded))
        onLocalSave()
    }
}

private fun skipBook(context: android.content.Context, catalog: BookCatalog, book: AudioBook,
    delta: Long, onLocalSave: () -> Unit) {
    if (PlaybackService.activeBook.value == book.id) {
        PlaybackService.send(context, skipAction(delta))
    } else {
        // Read the latest saved position so rapid taps accumulate even before playback starts.
        catalog.save(skippedSavedBook(catalog.all(), book, delta))
        onLocalSave()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SuiteTheme { AudiobookApp() } }
    }
}

@Composable
internal fun Label(text: String, modifier: Modifier = Modifier, size: Int = 18,
    secondary: Boolean = false, lines: Int = Int.MAX_VALUE) {
    val typography = ProtonTheme.typography
    val style = labelTypography(size, typography.headlineNorm, typography.defaultSmallNorm, typography.defaultNorm)
    BasicText(text, modifier, style = if (secondary) style.copy(color = SuiteColors.current().Muted) else style,
        maxLines = lines, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun Cover(uri: String?, size: androidx.compose.ui.unit.Dp = 64.dp) {
    val context = LocalContext.current
    val image = remember(uri) { uri?.let { loadCover(context, it) } }
    if (image == null) {
        val colors = SuiteColors.current()
        Box(Modifier.size(size).clip(ProtonTheme.shapes.medium)
            .background(Brush.verticalGradient(listOf(colors.Soft, colors.Accent.copy(alpha = 0.18f))))
            .testTag("generic-cover"), contentAlignment = Alignment.Center) {
            SuiteIcon(SuiteIcons.Play, size = minOf(size * 0.35f, 48.dp), accent = true)
        }
    } else Image(image, "Couverture", Modifier.size(size).clip(ProtonTheme.shapes.medium).testTag("book-cover"),
        contentScale = ContentScale.Crop)
}

@Composable
private fun AudiobookHeader(book: AudioBook?, settings: Boolean, onBack: () -> Unit, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (settings || book != null) {
            SuiteIconButton(SuiteIcons.Back, "Retour à la bibliothèque",
                onBack, Modifier.testTag("back-to-library"))
        }
        val title = if (settings) "Paramètres" else book?.title ?: "Bibliothèque"
        Label(title, Modifier.weight(1f), 24, lines = 2)
        if (!settings && book == null) {
            SuiteIconButton(CoreIcons.drawable.ic_proton_cog_wheel, "Paramètres", onSettings,
                Modifier.testTag("library-settings"), iconSize = 20.dp)
        }
    }
}

private class LibraryScanRequest(val uri: Uri, val grant: Boolean = false)

@Composable
private fun LibrarySettings(folderName: String?, scanning: Boolean, message: String?,
    onChoose: () -> Unit, onRefresh: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Label("Dossier de bibliothèque")
        Label(folderName ?: "Aucun dossier sélectionné", size = 14, secondary = true)
        Label("Un livre par sous-dossier contenant des pistes MP3 ou M4A.", size = 14, secondary = true)
        if (scanning) Label("Analyse du dossier…", size = 14)
        else {
            SuiteTextAction("Choisir un dossier", onChoose, Modifier.testTag("choose-library-folder"))
            if (folderName != null) SuiteTextAction("Actualiser", onRefresh, Modifier.testTag("refresh-library-folder"))
        }
        message?.let { Label(it, size = 14) }
    }
}

@Composable
fun AudiobookApp() {
    val context = LocalContext.current
    val catalog = remember(context) { BookCatalog(context) }
    var library by remember { mutableStateOf(LibraryState(catalog.refresh())) }
    var speed by remember { mutableFloatStateOf(catalog.speed) }
    var settings by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf(catalog.libraryFolderName) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    var scanRequest by remember { mutableStateOf(catalog.libraryFolder?.let { LibraryScanRequest(it) }) }
    BackHandler(enabled = settings) { settings = false }
    LaunchedEffect(scanRequest) {
        val request = scanRequest ?: return@LaunchedEffect
        scanMessage = null
        try {
            val knownIds = catalog.all().mapTo(mutableSetOf(), AudioBook::id)
            val scan = withContext(Dispatchers.IO) {
                if (request.grant) context.contentResolver.takePersistableUriPermission(request.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                catalog.scanLibrary(request.uri, knownIds)
            }
            catalog.saveLibraryScan(request.uri, scan)
            folderName = scan.name
            library = library.refreshed(catalog.refresh())
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            scanMessage = "Dossier inaccessible. Vérifiez le dossier ou choisissez-en un autre."
        } finally {
            if (scanRequest === request) scanRequest = null
        }
    }
    fun importBook(uri: Uri?, read: (Uri) -> AudioBook) {
        val outcome = importSelection(uri) { selectedUri ->
            context.contentResolver.takePersistableUriPermission(selectedUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            read(selectedUri)
            catalog.refresh()
        }
        library = library.afterImport(outcome)
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { importBook(it, catalog::importFile) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { importBook(it, catalog::importFolder) }
    val libraryPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scanRequest = LibraryScanRequest(uri, grant = true)
    }
    LaunchedEffect(Unit) { while (true) { delay(500); library = library.refreshed(catalog.refresh()) } }
    val book = library.selectedBook
    val colors = SuiteColors.current()
    Column(Modifier.fillMaxSize().background(colors.Background)
        .windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp).testTag("audiobook-app")) {
        AudiobookHeader(book, settings, onBack = {
            if (settings) settings = false else library = library.select(null)
        }, onSettings = { settings = true })
        if (settings) {
            LibrarySettings(folderName, scanRequest != null, scanMessage,
                onChoose = { libraryPicker.launch(catalog.libraryFolder) },
                onRefresh = { catalog.libraryFolder?.let { scanRequest = LibraryScanRequest(it) } })
        } else if (book == null) {
            LibraryContents(library.books, library.importMessage, { library = library.select(it) },
                { filePicker.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/x-m4a", "*/*")) },
                { folderPicker.launch(null) })
        } else {
            PlayerScreen(book, speed, onSpeed = { value ->
                speed = value
                catalog.speed = value
                PlaybackService.send(context, "speed")
            }, onSeek = { requested ->
                seekBook(context, catalog, book, requested) { library = library.refreshed(catalog.refresh()) }
            }, onSkip = { delta ->
                skipBook(context, catalog, book, delta) { library = library.refreshed(catalog.refresh()) }
            }, modifier = Modifier.weight(1f))
        }
    }
}
