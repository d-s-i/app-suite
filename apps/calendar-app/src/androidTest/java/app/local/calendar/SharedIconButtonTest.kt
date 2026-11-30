package app.local.calendar

import androidx.activity.compose.setContent
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import app.suite.design.SuiteIconButton
import app.suite.design.SuiteIcons
import app.suite.design.SuiteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SharedIconButtonTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun iconActionHasSharedAccessibleTargetAndInvokesCaller() {
        var clicks = 0
        ui.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                SuiteTheme {
                    SuiteIconButton(SuiteIcons.Back, "Retour", { clicks++ }, Modifier.testTag("shared-back"))
                }
            }
        }
        ui.onNodeWithTag("shared-back").assert(hasContentDescription("Retour"))
            .assertHasClickAction().performClick()
        ui.runOnIdle { assertEquals(1, clicks) }
    }
}
