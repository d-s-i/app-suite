package app.local.audiobook

import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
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
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SuiteTheme { AudiobookApp() } }
    }
}

@Composable
internal fun Label(text: String, modifier: Modifier = Modifier, size: Int = 18) {
    val typography = ProtonTheme.typography
    val style = when (size) {
        24 -> typography.headlineNorm
        14 -> typography.defaultSmallNorm
        16, 18 -> typography.defaultNorm
        else -> typography.defaultNorm.copy(fontSize = size.sp)
    }
    BasicText(text, modifier, style = style)
}

@Composable
internal fun Cover(uri: String?, size: androidx.compose.ui.unit.Dp = 64.dp) {
    val context = LocalContext.current
    val image = remember(uri) {
        if (uri == null) null else try {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(context, Uri.parse(uri))
                r.embeddedPicture?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
            } finally { r.release() }
        } catch (_: Exception) { null }
    }
    if (image == null) Box(Modifier.size(size).background(SuiteColors.current().Soft, ProtonTheme.shapes.medium)
        .testTag("generic-cover"), contentAlignment = Alignment.Center) {
        SuiteIcon(SuiteIcons.AudioFile, size = minOf(size * 0.35f, 48.dp))
    }
    else Image(image, "Couverture", Modifier.size(size).testTag("book-cover"))
}

@Composable
fun AudiobookApp() {
    val context = LocalContext.current
    val catalog = remember(context) { BookCatalog(context) }
    var books by remember { mutableStateOf(catalog.refresh()) }
    var selected by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var speed by remember { mutableFloatStateOf(catalog.speed) }
    var clock by remember { mutableLongStateOf(0L) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            catalog.importFile(uri); books = catalog.refresh(); message = null
        } catch (e: Exception) { message = e.message ?: "Import impossible" }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) try {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            catalog.importFolder(uri); books = catalog.refresh(); message = null
        } catch (e: Exception) { message = e.message ?: "Import impossible" }
    }
    LaunchedEffect(Unit) { while (true) { delay(500); clock++; books = catalog.refresh() } }
    val book = books.firstOrNull { it.id == selected }
    Column(Modifier.fillMaxSize().background(SuiteColors.current().Background)
        .windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp).testTag("audiobook-app")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (book != null) SuiteIconButton(SuiteIcons.Back, "Retour à la bibliothèque",
                { selected = null }, Modifier.testTag("back-to-library"))
            Label(if (book == null) "Bibliothèque" else book.title, Modifier.weight(1f), 24)
        }
        if (book == null) {
            Column(horizontalAlignment = Alignment.Start) {
                SuiteTextAction("Ajouter un fichier", { filePicker.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/x-m4a", "*/*")) },
                    Modifier.testTag("add-file"))
                SuiteTextAction("Ajouter un dossier", { folderPicker.launch(null) }, Modifier.testTag("add-folder"))
            }
            message?.let { Label(it) }
            LazyColumn {
                items(books, key = { it.id }) { item ->
                    Row(Modifier.fillMaxWidth().clickable { selected = item.id }.padding(vertical = 10.dp)
                        .testTag("book-${item.title}"), verticalAlignment = Alignment.CenterVertically) {
                        Cover(item.coverUri)
                        Column(Modifier.padding(start = 12.dp)) {
                            Label(item.title)
                            Label(item.author, size = 14)
                            Label(formatDuration(item.duration), size = 14)
                            if (item.missing) Label("Fichier introuvable", size = 14)
                        }
                    }
                }
            }
        } else {
            PlayerScreen(book, speed, onSpeed = { value ->
                speed = value
                catalog.speed = value
                PlaybackService.send(context, "speed")
            }, modifier = Modifier.weight(1f))
        }
    }
}
