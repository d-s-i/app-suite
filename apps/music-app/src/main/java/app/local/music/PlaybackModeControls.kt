package app.local.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.suite.design.*


@Composable
internal fun RepeatButton(mode: PlaybackMode, setMode: (PlaybackMode) -> Unit) {
    Box {
        val active = mode == PlaybackMode.REPEAT_TRACK
        MusicIconButton(SuiteIcons.Repeat, repeatDescription(mode), { setMode(mode.toggleRepeat()) },
            accentIcon = active)
        if (active) ActiveDot(Modifier.align(Alignment.BottomCenter).offset(y = (-3).dp))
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

private fun repeatDescription(mode: PlaybackMode) = "Répéter : ${mode.label}"
private fun shuffleDescription(shuffle: Boolean) = if (shuffle) "Aléatoire : oui" else "Aléatoire : non"
