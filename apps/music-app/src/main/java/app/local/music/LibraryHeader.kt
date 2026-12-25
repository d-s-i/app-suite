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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.suite.design.SuiteColors

@Composable
internal fun LibraryHeader(tracks: List<Track>, openQueue: () -> Unit, compact: Boolean) {
    val colors = SuiteColors.current()
    val summary = remember(tracks) { librarySummary(tracks.size, tracks.sumOf { it.durationMs }) }
    BasicText("Musiques", Modifier.fillMaxWidth().padding(top = if (compact) 4.dp else 16.dp)
        .testTag("library-heading"), style = TextStyle(color = colors.Ink, fontSize = 28.sp,
        fontWeight = FontWeight.Bold))
    Row(Modifier.fillMaxWidth().padding(bottom = if (compact) 4.dp else 8.dp).testTag("library-controls"),
        verticalAlignment = Alignment.CenterVertically) {
        BasicText(summary, Modifier.weight(1f).padding(end = 8.dp).testTag("library-summary"),
            style = TextStyle(color = colors.Muted, fontSize = 13.sp))
        MusicIconButton(R.drawable.ic_music_queue, "Ouvrir la file d’attente", openQueue)
    }
}

internal fun librarySummary(count: Int, durationMs: Long): String {
    val unit = if (count == 1) "morceau" else "morceaux"
    val seconds = durationMs / 1_000
    val duration = when {
        seconds >= 3_600 -> "${seconds / 3_600} h ${seconds / 60 % 60} min"
        seconds >= 60 -> "${seconds / 60} min"
        else -> "$seconds s"
    }
    return "$count $unit · $duration"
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
