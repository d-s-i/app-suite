package app.local.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.suite.design.SuiteColors
import me.proton.core.compose.theme.ProtonTheme
import me.proton.core.compose.theme.defaultNorm

/** Presentation only: the editor still owns draft, consent and save/error transitions. */
@Composable
internal fun EventResetWarning(onConfirm: () -> Unit, onCancel: () -> Unit) {
    Box(Modifier.fillMaxSize().background(SuiteColors.current().Background).testTag("event-reset-warning"),
        contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().padding(24.dp)) {
            BasicText("Changing the series will reset affected individual modifications; deleted occurrences may return.",
                Modifier.testTag("event-reset-message"), style = ProtonTheme.typography.defaultNorm)
            EventButton("Confirm reset", "event-reset-confirm", onConfirm)
            EventButton("Cancel", "event-reset-cancel", onCancel)
        }
    }
}
