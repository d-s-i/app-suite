package app.local.music

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.suite.design.SuiteColors
import app.suite.design.SuiteIcons

@Composable
internal fun LibraryHeader(tracks: List<Track>, playing: Boolean, shuffle: Boolean, toggleShuffle: () -> Unit,
    openQueue: () -> Unit, compact: Boolean, primarySize: Dp, togglePlayback: () -> Unit) {
    val colors = SuiteColors.current()
    Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 4.dp else 16.dp).testTag("library-heading"), verticalAlignment = Alignment.CenterVertically) {
        BasicText("Musiques", Modifier.weight(1f), style = TextStyle(color = colors.Ink, fontSize = 28.sp,
            fontWeight = FontWeight.Bold))
        MusicIconButton(R.drawable.ic_music_queue, "Ouvrir la file d’attente", openQueue)
    }
    if (tracks.isEmpty()) return
    val duration = remember(tracks) { tracks.sumOf { it.durationMs } }
    BasicText("${duration / 60_000} min", style = TextStyle(color = colors.Muted, fontSize = 13.sp))
    LibraryControls(playing, shuffle, toggleShuffle, compact, primarySize, togglePlayback)
}

@Composable
private fun LibraryControls(playing: Boolean, shuffle: Boolean, toggleShuffle: () -> Unit,
    compact: Boolean, primarySize: Dp, togglePlayback: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = if (compact) 4.dp else 8.dp, bottom = if (compact) 8.dp else 16.dp)
        .testTag("library-controls"),
        horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        ShuffleButton(shuffle, toggleShuffle)
        MusicIconButton(if (playing) SuiteIcons.Pause else SuiteIcons.Play,
            if (playing) "Mettre les fichiers locaux en pause" else "Lire les fichiers locaux",
            togglePlayback, size = primarySize, emphasized = true, iconSize = primarySize / 2)
    }
}

@Composable
internal fun AddedToQueueNotice(openQueue: () -> Unit) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp).clip(shape)
            .background(Color.White).border(1.dp, Color.Black.copy(alpha = .10f), shape)
            .padding(start = 16.dp).testTag("queue-notice"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText("Ajouté à la file d’attente", Modifier.weight(1f),
            style = TextStyle(color = Color.Black, fontSize = 13.sp))
        Box(Modifier.heightIn(min = 48.dp).pointerHoverIcon(PointerIcon.Hand)
            .clickable(role = Role.Button, onClick = openQueue).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center) {
            BasicText("Ouvrir", style = TextStyle(color = Color(0xFF127E38), fontSize = 13.sp,
                fontWeight = FontWeight.Bold))
        }
    }
}
