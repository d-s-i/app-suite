package app.local.music

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.suite.design.SuiteColors
import app.suite.design.SuiteIcon
import app.suite.design.SuiteIcons
import app.suite.design.SuiteTextAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.defaultNorm
import me.proton.core.compose.theme.defaultSmallNorm


@Composable
internal fun FlowBottomNavigation(section: FlowSection, onSelect: (FlowSection) -> Unit) = FlowControlFeedback {
    val colors = SuiteColors.current()
    Column(Modifier.fillMaxWidth().background(colors.Background).testTag("flow-bottom-navigation")) {
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.Line))
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            FlowNavigationTab("Musique", R.drawable.ic_flow_nav_music, "flow-tab-music",
                section == FlowSection.MUSIC, Modifier.weight(1f)) { onSelect(FlowSection.MUSIC) }
            FlowNavigationTab("Livres", R.drawable.ic_flow_nav_books, "flow-tab-audiobooks",
                section == FlowSection.AUDIOBOOKS, Modifier.weight(1f)) { onSelect(FlowSection.AUDIOBOOKS) }
        }
    }
}

@Composable
private fun FlowNavigationTab(label: String, icon: Int, tag: String, selected: Boolean,
    modifier: Modifier, onClick: () -> Unit) {
    val colors = SuiteColors.current()
    Column(modifier.testTag(tag).flowHandPointer().selectable(selected = selected, role = Role.Tab, onClick = onClick)
        .heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        SuiteIcon(icon, Modifier.testTag("$tag-icon"), size = 22.dp, accent = selected)
        Spacer(Modifier.height(2.dp))
        BasicText(label, Modifier.testTag("$tag-label"), style = ProtonTheme.typography.defaultSmallNorm.copy(
            color = if (selected) colors.Accent else colors.Muted))
    }
}

@Composable
internal fun AudiobookLibraryScreen(books: List<AudiobookBook>, progressFor: (String) -> BookProgress?,
    selectedStatus: AudiobookStatus?, rootName: String?, scanning: Boolean, miniPlayerVisible: Boolean, message: String?,
    playingBookId: String?, onSelectStatus: (AudiobookStatus?) -> Unit, onChooseRoot: () -> Unit,
    onSelectBook: (String) -> Unit, onToggleBook: (AudiobookBook) -> Unit) = FlowControlFeedback {
    val colors = SuiteColors.current()
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to lerp(colors.Background, colors.Accent, .26f),
        .34f to colors.Background, 1f to colors.Background)).padding(horizontal = 16.dp).testTag("audiobook-library")) {
        AudiobookLibraryHeading(rootName == null, scanning, message, onChooseRoot)
        val visible = books.filter { selectedStatus == null || audiobookStatus(it.tracks, progressFor(it.id)) == selectedStatus }
        if (rootName != null) {
            AudiobookFilters(selectedStatus, onSelectStatus)
            BookLabel("${visible.size} ${if (visible.size == 1) "livre" else "livres"}",
                Modifier.padding(vertical = 6.dp).testTag("audiobook-count"), size = 14, secondary = true)
        }
        if (visible.isEmpty()) {
            EmptyAudiobookLibrary(rootName != null, scanning, selectedStatus != null,
                Modifier.weight(1f)) { onSelectStatus(null) }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("audiobook-book-list"),
                contentPadding = PaddingValues(bottom = if (miniPlayerVisible) 88.dp else 16.dp)) {
                itemsIndexed(visible, key = { _, book -> book.id }) { _, book ->
                    AudiobookBookCard(book, progressFor(book.id), playingBookId == book.id,
                        { onSelectBook(book.id) }, { onToggleBook(book) })
                }
            }
        }
    }
}

@Composable
private fun AudiobookLibraryHeading(needsRoot: Boolean, scanning: Boolean, message: String?, onChooseRoot: () -> Unit) {
    BookLabel("Livres audio", Modifier.padding(top = 12.dp, bottom = 8.dp), size = 24)
    if (needsRoot) {
        SuiteTextAction(if (scanning) "Analyse du dossier…" else "Choisir Audiobooks/", onChooseRoot,
            Modifier.fillMaxWidth().flowHandPointer().testTag("choose-audiobooks-folder"), emphasized = true)
    }
    message?.let { BookLabel(it, Modifier.padding(vertical = 8.dp), size = 14, secondary = true) }
}

@Composable
private fun EmptyAudiobookLibrary(hasRoot: Boolean, scanning: Boolean, filtered: Boolean, modifier: Modifier,
    onClearFilter: () -> Unit) {
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())
        .padding(vertical = 12.dp).testTag("audiobook-empty-state"),
        horizontalAlignment = Alignment.CenterHorizontally) {
        BookLabel(emptyLibraryHint(hasRoot, scanning, filtered), size = 16, secondary = true)
        if (!scanning && filtered) {
            SuiteTextAction("Afficher tous les livres", onClearFilter, Modifier.flowHandPointer())
        }
    }
}

private fun emptyLibraryHint(hasRoot: Boolean, scanning: Boolean, filtered: Boolean): String = when {
    scanning -> "Analyse du dossier…"
    !hasRoot -> "Choisis le dossier Audiobooks/ pour commencer."
    filtered -> "Aucun livre ne correspond à ce filtre."
    else -> "Aucun livre dans Audiobooks/."
}

@Composable
private fun AudiobookFilters(selected: AudiobookStatus?, onSelect: (AudiobookStatus?) -> Unit) {
    val colors = SuiteColors.current()
    val shape = RoundedCornerShape(percent = 50)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup()
        .testTag("audiobook-filters"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Triple(null, "Tous", "filter-all"),
            Triple(AudiobookStatus.NOT_STARTED, "Pas commencés", "filter-not-started"),
            Triple(AudiobookStatus.IN_PROGRESS, "En cours", "filter-in-progress"),
            Triple(AudiobookStatus.FINISHED, "Terminés", "filter-finished")).forEach { (status, label, tag) ->
            val active = selected == status
            Box(Modifier.testTag(tag).flowHandPointer().selectable(active, role = Role.Tab, onClick = { onSelect(status) })
                .heightIn(min = 48.dp).padding(vertical = 4.dp)
                .background(if (active) colors.Soft else colors.Background, shape)
                .border(1.dp, if (active) colors.Accent else colors.Line, shape)
                .padding(horizontal = 12.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                BasicText(label, style = ProtonTheme.typography.defaultSmallNorm.copy(
                    color = if (active) colors.Accent else colors.Ink))
            }
        }
    }
}

@Composable
private fun AudiobookBookCard(book: AudiobookBook, progress: BookProgress?, playing: Boolean,
    onOpen: () -> Unit, onToggle: () -> Unit) {
    val colors = SuiteColors.current()
    val status = audiobookStatus(book.tracks, progress)
    val position = audiobookTotalPosition(book.tracks, progress)
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).testTag("book-card-${book.title}").flowHandPointer()
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                AudiobookCover(book.coverUri, 64.dp)
                Column(Modifier.weight(1f).padding(start = 12.dp, end = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BookLabel(book.title, size = 18, lines = 2)
                    BookLabel(book.author, size = 14, secondary = true, lines = 1)
                    AudiobookCardProgress(status, position, book.durationMs)
                }
            }
            AudiobookQuickPlayback(book.title, status, playing, onToggle)
        }
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.Line))
    }
}

@Composable
private fun AudiobookCardProgress(status: AudiobookStatus, position: Long, duration: Long) {
    val summary = when (status) {
        AudiobookStatus.NOT_STARTED -> "Pas commencé · ${formatBookDuration(duration)}"
        AudiobookStatus.IN_PROGRESS -> "En cours · ${formatBookDuration((duration - position).coerceAtLeast(0))} de lecture restante"
        AudiobookStatus.FINISHED -> "Terminé"
    }
    BookLabel(summary, size = 14, secondary = true)
    if (status == AudiobookStatus.IN_PROGRESS) {
        AudiobookProgressBar(position, duration, Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}

@Composable
private fun AudiobookQuickPlayback(title: String, status: AudiobookStatus, playing: Boolean, onToggle: () -> Unit) {
    val action = when {
        playing -> "Mettre en pause"
        status == AudiobookStatus.IN_PROGRESS -> "Reprendre"
        status == AudiobookStatus.FINISHED -> "Réécouter"
        else -> "Écouter"
    }
    MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play, "$action : $title", onToggle,
        Modifier.testTag("book-direct-play-$title"))
}

@Composable
internal fun AudiobookMiniPlayer(book: AudiobookBook, progress: BookProgress?, positionMs: Long,
    playing: Boolean, onOpen: () -> Unit, onToggle: () -> Unit) = FlowControlFeedback {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().background(colors.Soft, ProtonTheme.shapes.medium).padding(horizontal = 8.dp, vertical = 6.dp)
        .testTag("audiobook-mini-player"), verticalAlignment = Alignment.CenterVertically) {
        AudiobookCover(book.coverUri, 48.dp)
        Column(Modifier.weight(1f).flowHandPointer().clickable(onClick = onOpen).padding(horizontal = 8.dp).testTag("audiobook-mini-title")) {
            BookLabel(book.title, size = 14, lines = 1)
            val track = book.tracks.firstOrNull { it.id == progress?.trackId }
            BookLabel(track?.let { displayTrackTitle(it.title ?: it.name) } ?: formatBookDuration(positionMs),
                size = 12, secondary = true, lines = 1)
            AudiobookProgressBar(positionMs, book.durationMs, Modifier.fillMaxWidth())
        }
        MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play,
            if (playing) "Pause le livre" else "Reprend le livre", onToggle, Modifier.testTag("audiobook-mini-toggle"))
    }
}

@Composable
private fun AudiobookProgressBar(position: Long, duration: Long, modifier: Modifier = Modifier) {
    val colors = SuiteColors.current()
    val fraction = if (duration <= 0) 0f else (position.toFloat() / duration).coerceIn(0f, 1f)
    Box(modifier.height(3.dp).background(colors.Line)) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(colors.Accent))
    }
}

@Composable
internal fun AudiobookCover(uri: String?, size: androidx.compose.ui.unit.Dp) {
    val context = LocalContext.current
    var image by remember(uri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(uri) {
        image = withContext(Dispatchers.IO) { readAudiobookCover(context, uri) }
    }
    val bitmap = image
    if (bitmap != null) {
        androidx.compose.foundation.Image(bitmap.asImageBitmap(), "Couverture du livre",
            Modifier.size(size).clip(ProtonTheme.shapes.medium).testTag("audiobook-cover"),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    } else {
        val colors = SuiteColors.current()
        Box(Modifier.size(size).clip(ProtonTheme.shapes.medium)
            .background(colors.Soft).testTag("generic-audiobook-cover"), contentAlignment = Alignment.Center) {
            SuiteIcon(SuiteIcons.AudioFile, size = minOf(size * .42f, 48.dp), accent = true)
        }
    }
}

private fun readAudiobookCover(context: android.content.Context, rawUri: String?): android.graphics.Bitmap? {
    if (rawUri == null) return null
    val retriever = MediaMetadataRetriever()
    return try {
        context.contentResolver.openFileDescriptor(Uri.parse(rawUri), "r")?.use { retriever.setDataSource(it.fileDescriptor) }
        val picture = retriever.embeddedPicture ?: return null
        BitmapFactory.decodeByteArray(picture, 0, picture.size)
    } catch (_: Exception) { null } finally { runCatching { retriever.release() } }
}

@Composable
internal fun BookLabel(text: String, modifier: Modifier = Modifier, size: Int = 16,
    secondary: Boolean = false, lines: Int = Int.MAX_VALUE) {
    val style = if (secondary) ProtonTheme.typography.defaultSmallNorm else ProtonTheme.typography.defaultNorm
    BasicText(text, modifier, style = style.copy(fontSize = size.sp,
        color = if (secondary) SuiteColors.current().Muted else SuiteColors.current().Ink),
        maxLines = lines, overflow = TextOverflow.Ellipsis)
}

internal fun formatBookDuration(value: Long): String {
    val seconds = value.coerceAtLeast(0) / 1000
    return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}
