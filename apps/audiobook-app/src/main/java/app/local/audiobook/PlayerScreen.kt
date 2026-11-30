package app.local.audiobook

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.suite.design.SuiteColors
import app.suite.design.SuiteTextAction
import app.suite.design.SuiteIconButton
import app.suite.design.SuiteIcons

/** Audible-inspired placement only: no third-party artwork, components or assets. */
@Composable
internal fun PlayerScreen(book: AudioBook, speed: Float, onSpeed: (Float) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val colors = SuiteColors.current()
    val active = PlaybackService.activeBook.value == book.id
    val playing = active && PlaybackService.playing.value
    val position = if (active) PlaybackService.elapsed.value else book.position
    val hasChapters = book.folder && book.tracks.size > 1
    var showChapters by remember(book.id) { mutableStateOf(false) }
    var showSpeeds by remember(book.id) { mutableStateOf(false) }
    val currentChapter = if (active) PlaybackService.chapter.value else chapterAt(book.tracks.map { it.duration }, position)

    Column(modifier.fillMaxSize().testTag("player-screen")) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val size = minOf(maxWidth * 0.72f, maxHeight * 0.85f, 260.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Cover(book.coverUri, size)
                Spacer(Modifier.height(12.dp))
                Label(book.author, size = 14)
            }
        }
        if (hasChapters && !book.missing) {
            SuiteTextAction("Chapitres · ${book.tracks[currentChapter.coerceIn(book.tracks.indices)].name}", {
                showChapters = !showChapters
                showSpeeds = false
            }, Modifier.fillMaxWidth().testTag("open-chapters"))
        }
        if (book.missing) Label("Fichier introuvable", Modifier.padding(vertical = 12.dp))

        val fraction = if (book.duration > 0) (position.toFloat() / book.duration).coerceIn(0f, 1f) else 0f
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(5.dp).background(colors.Line).testTag("progress")) {
            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(colors.Accent))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Label(formatDuration(position), Modifier.testTag("elapsed"), 14)
            Label(formatDuration((book.duration - position).coerceAtLeast(0)), Modifier.testTag("remaining"), 14)
        }
        Spacer(Modifier.height(16.dp))
        if (!book.missing) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                if (hasChapters) SuiteIconButton(SuiteIcons.Chapter, "Chapitre précédent",
                    { PlaybackService.send(context, "previous") }, Modifier.testTag("previous-chapter"), mirrored = true)
                else Spacer(Modifier.width(48.dp))
                SkipButton("Reculer de 15 secondes", "backward", mirrored = true) {
                    PlaybackService.send(context, "backward")
                }
                SuiteIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play,
                    if (playing) "Pause" else "Lire",
                    { PlaybackService.send(context, if (active) if (playing) "pause" else "resume" else "open", book.id) },
                    Modifier.testTag("play-pause"), size = 68.dp, iconSize = 30.dp, emphasized = true)
                SkipButton("Avancer de 15 secondes", "forward") {
                    PlaybackService.send(context, "forward")
                }
                if (hasChapters) SuiteIconButton(SuiteIcons.Chapter, "Chapitre suivant",
                    { PlaybackService.send(context, "next") }, Modifier.testTag("next-chapter"))
                else Spacer(Modifier.width(48.dp))
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                SuiteTextAction("${speed}×  Vitesse", {
                    showSpeeds = !showSpeeds
                    showChapters = false
                }, Modifier.testTag("open-speeds"))
            }
            if (showChapters && hasChapters) {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 180.dp).testTag("chapter-list")) {
                    itemsIndexed(book.tracks) { index, track ->
                        SuiteTextAction(track.name, {
                            PlaybackService.chapter.value = index
                            PlaybackService.send(context, "chapter")
                            showChapters = false
                        }, Modifier.fillMaxWidth().testTag("chapter-$index"), emphasized = index == currentChapter)
                    }
                }
            }
            if (showSpeeds) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("speed-list")) {
                    SPEEDS.forEach { value ->
                        SuiteTextAction("${value}×", {
                            onSpeed(value)
                            showSpeeds = false
                        }, Modifier.testTag("speed-$value"), emphasized = speed == value)
                    }
                }
            }
        }
    }
}

@Composable
private fun SkipButton(description: String, tag: String, mirrored: Boolean = false, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        SuiteIconButton(SuiteIcons.Skip, description, onClick, Modifier.testTag(tag), mirrored = mirrored)
        Label("15", size = 14)
    }
}
