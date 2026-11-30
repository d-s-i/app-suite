package app.suite.design

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.proton.core.presentation.R as CoreIcons

/** Shared visual vocabulary; the meaning and callbacks remain app-local. */
object SuiteIcons {
    val Back = CoreIcons.drawable.ic_proton_arrow_left
    val Add = CoreIcons.drawable.ic_proton_plus
    val Menu = CoreIcons.drawable.ic_proton_hamburger
    val Edit = CoreIcons.drawable.ic_proton_pencil
    val Delete = CoreIcons.drawable.ic_proton_trash
    val Play = CoreIcons.drawable.ic_proton_play_filled
    val Pause = CoreIcons.drawable.ic_proton_pause_filled
    val Skip = CoreIcons.drawable.ic_proton_arrow_rotate_right
    val Chapter = CoreIcons.drawable.ic_proton_forward
    val AudioFile = CoreIcons.drawable.ic_proton_file_type_audio_24
    val Clock = R.drawable.ic_proton_clock
    val Earth = R.drawable.ic_proton_earth
    val Repeat = R.drawable.ic_proton_arrows_rotate
    val Description = R.drawable.ic_proton_text_align_left
}

private fun iconScale(mirrored: Boolean): Float = if (mirrored) -1f else 1f
private fun accentTint(accent: Boolean, accentColor: Color, ink: Color): Color = if (accent) accentColor else ink
private fun iconTint(inverted: Boolean, accent: Boolean, palette: SuitePalette): Color =
    if (inverted) palette.OnAccent else accentTint(accent, palette.Accent, palette.Ink)

@Composable
fun SuiteIcon(resource: Int, modifier: Modifier = Modifier, size: Dp = 24.dp,
    accent: Boolean = false, inverted: Boolean = false, mirrored: Boolean = false) {
    val palette = SuiteColors.current()
    Image(painterResource(resource), contentDescription = null,
        modifier = modifier.size(size).graphicsLayer { scaleX = iconScale(mirrored) },
        colorFilter = ColorFilter.tint(iconTint(inverted, accent, palette)))
}

/** The same 48dp touch/semantic target and icon size in every consuming app. */
@Composable
fun SuiteIconButton(resource: Int, label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    size: Dp = 48.dp, iconSize: Dp = 24.dp, emphasized: Boolean = false,
    mirrored: Boolean = false, accentIcon: Boolean = false, iconModifier: Modifier = Modifier) {
    val palette = SuiteColors.current()
    Box(modifier.size(size)
        .then(if (emphasized) Modifier.background(palette.Accent, CircleShape) else Modifier)
        .semantics { contentDescription = label }
        .clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        SuiteIcon(resource, iconModifier, iconSize, accent = accentIcon, inverted = emphasized, mirrored = mirrored)
    }
}
