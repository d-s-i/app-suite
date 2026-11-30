package app.suite.design

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.proton.core.compose.component.ProtonTextButton
import me.proton.core.compose.component.protonTextButtonColors
import me.proton.core.compose.theme.ProtonTheme

/** Shared presentation adapter around an upstream Proton text button; no app data or behavior. */
@Composable
fun SuiteTextAction(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, emphasized: Boolean = true) {
    ProtonTextButton(
        onClick = onClick, modifier = modifier.heightIn(min = 48.dp),
        colors = ButtonDefaults.protonTextButtonColors(
            contentColor = if (emphasized) ProtonTheme.colors.textAccent else ProtonTheme.colors.textWeak
        )
    ) { Text(label) }
}
