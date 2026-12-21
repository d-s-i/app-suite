package app.local.audiobook

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.suite.design.SuiteColors
import app.suite.design.SuiteTextAction
import app.suite.design.SuiteIcon
import app.suite.design.SuiteIcons
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.defaultSmallNorm

@Composable
internal fun ColumnScope.LibraryContents(books: List<AudioBook>, message: String?, onSelect: (String) -> Unit,
    addFile: () -> Unit, addFolder: () -> Unit) {
    val colors = SuiteColors.current()
    Spacer(Modifier.height(8.dp))
    Label(libraryCountLabel(books.size),
        Modifier.testTag("library-count"), size = 14, secondary = true)
    Spacer(Modifier.height(24.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SuiteTextAction("Ajouter un fichier", addFile,
            Modifier.fillMaxWidth().background(colors.Soft, ProtonTheme.shapes.medium).testTag("add-file"))
        SuiteTextAction("Ajouter un dossier", addFolder,
            Modifier.fillMaxWidth().background(colors.Soft, ProtonTheme.shapes.medium).testTag("add-folder"))
    }
    message?.let { Label(it, Modifier.padding(top = 12.dp), size = 14) }
    Spacer(Modifier.height(24.dp))
    if (books.isEmpty()) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxWidth().background(colors.Soft, ProtonTheme.shapes.medium)
                .padding(horizontal = 24.dp, vertical = 32.dp).testTag("empty-library"),
                horizontalAlignment = Alignment.CenterHorizontally) {
                SuiteIcon(SuiteIcons.Play, size = 40.dp, accent = true)
                Spacer(Modifier.height(16.dp))
                Label("Aucun livre ajouté", size = 18)
                Spacer(Modifier.height(8.dp))
                Label("Choisissez un fichier ou un dossier audio pour commencer.", size = 14, secondary = true)
            }
        }
    } else {
        LazyColumn(Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)) {
            items(books, key = { it.id }) { item ->
                LibraryCard(item, onSelect)
            }
        }
    }
}

@Composable
private fun LibraryCard(item: AudioBook, onSelect: (String) -> Unit) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().border(1.dp, colors.Line, ProtonTheme.shapes.medium)
        .background(colors.Soft, ProtonTheme.shapes.medium).clickable { onSelect(item.id) }
        .padding(12.dp).testTag("book-${item.title}"), verticalAlignment = Alignment.CenterVertically) {
        Cover(item.coverUri)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Label(item.title, size = 18, lines = 2)
            Label(item.author, size = 14, secondary = true)
            Label(formatDuration(item.duration), size = 14, secondary = true)
            if (item.missing) BasicText("Fichier introuvable",
                style = ProtonTheme.typography.defaultSmallNorm.copy(color = colors.Error))
            savedProgressFraction(item)?.let { fraction ->
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(3.dp).background(colors.Line)) {
                    Box(Modifier.fillMaxWidth(fraction)
                        .fillMaxHeight().background(colors.Accent))
                }
            }
        }
    }
}
