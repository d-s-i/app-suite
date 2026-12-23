package app.local.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.suite.design.*


@Composable
internal fun PlaybackModeIcons(mode: PlaybackMode, setMode: (PlaybackMode) -> Unit, shuffle: Boolean,
    toggleShuffle: () -> Unit, previous: (() -> Unit)? = null, next: (() -> Unit)? = null,
    transport: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (transport == null) Arrangement.End else Arrangement.SpaceBetween) {
        ShuffleButton(shuffle, toggleShuffle)
        if (previous != null) MusicIconButton(R.drawable.ic_music_next_track, "Titre précédent", previous, mirrored = true)
        transport?.invoke()
        if (next != null) MusicIconButton(R.drawable.ic_music_next_track, "Titre suivant", next)
        Box {
            MusicIconButton(SuiteIcons.Repeat, repeatDescription(mode), { setMode(mode.cycle()) },
                accentIcon = mode != PlaybackMode.NEXT)
            if (mode == PlaybackMode.REPEAT_TRACK) RepeatOneBadge(Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
internal fun ShuffleButton(shuffle: Boolean, toggleShuffle: () -> Unit) {
    Box {
        MusicIconButton(R.drawable.ic_music_shuffle, shuffleDescription(shuffle), toggleShuffle, accentIcon = shuffle)
        if (shuffle) ActiveDot(Modifier.align(Alignment.BottomCenter).offset(y = (-3).dp))
    }
}

@Composable
private fun ActiveDot(modifier: Modifier) {
    Box(modifier.size(4.dp).background(SuiteColors.current().Accent, CircleShape))
}

@Composable
private fun RepeatOneBadge(modifier: Modifier) {
    val colors = SuiteColors.current()
    Box(modifier.background(colors.Accent, CircleShape).size(12.dp), contentAlignment = Alignment.Center) {
        BasicText("1", style = TextStyle(color = colors.OnAccent, fontSize = 8.sp))
    }
}

private fun repeatDescription(mode: PlaybackMode) = "Répéter : ${mode.label}"
private fun shuffleDescription(shuffle: Boolean) = if (shuffle) "Aléatoire : oui" else "Aléatoire : non"
