package app.suite.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import me.proton.core.compose.theme.ProtonTheme

/** Existing Calendar palette, shared without imposing application behavior or a new theme. */
object SuiteColors {
    val Ink = Color(0xFF242336)
    val Muted = Color(0xFF93919E)
    val Accent = Color(0xFF6D4AFF)
    val Line = Color(0xFFE5E4EA)
    val Soft = Color(0xFFF4F1FF)

    @Composable fun current(): SuitePalette = LocalSuitePalette.current
}

/** The two applications use the same Proton Core day/night color resources, not copied color values. */
data class SuitePalette(
    val Ink: Color, val Muted: Color, val Accent: Color, val Line: Color,
    val Soft: Color, val Background: Color, val OnAccent: Color, val Error: Color
)

private val LocalSuitePalette = staticCompositionLocalOf {
    SuitePalette(SuiteColors.Ink, SuiteColors.Muted, SuiteColors.Accent, SuiteColors.Line,
        SuiteColors.Soft, Color.White, Color.White, Color(0xFFAF2030))
}

@Composable
fun SuiteTheme(content: @Composable () -> Unit) {
    ProtonTheme {
        val colors = ProtonTheme.colors
        val palette = SuitePalette(
            Ink = colors.textNorm,
            Muted = colors.textWeak,
            Accent = colors.brandNorm,
            Line = colors.separatorNorm,
            Soft = colors.backgroundSecondary,
            Background = colors.backgroundNorm,
            OnAccent = Color.White,
            Error = colors.notificationError
        )
        CompositionLocalProvider(LocalSuitePalette provides palette, content = content)
    }
}
