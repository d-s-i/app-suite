package app.local.music

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.suite.design.SuiteColors

@Composable
internal fun LibraryPlaybackIndicator(playing: Boolean) {
    val color = SuiteColors.current().Accent
    val modifier = Modifier.size(11.dp, 12.dp).semantics {
        contentDescription = if (playing) "Morceau en cours de lecture" else "Morceau en pause"
    }
    if (!playing) {
        Canvas(modifier) {
            repeat(3) { index -> drawCircle(color, size.width * .08f,
                Offset(size.width * (.14f + .36f * index), center.y)) }
        }
        return
    }
    val transition = rememberInfiniteTransition(label = "library playback")
    val first = transition.animateFloat(.25f, .8f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "first bar")
    val middle = transition.animateFloat(.9f, .35f, infiniteRepeatable(tween(320), RepeatMode.Reverse), label = "middle bar")
    val last = transition.animateFloat(.42f, .95f, infiniteRepeatable(tween(510), RepeatMode.Reverse), label = "last bar")
    Canvas(modifier) {
        listOf(first.value, middle.value, last.value).forEachIndexed { index, fraction ->
            val height = size.height * fraction
            drawRect(color, Offset(size.width * .36f * index, size.height - height), Size(size.width * .21f, height))
        }
    }
}
