package app.local.music

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class LibraryQueueAccessTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun queueCanBeOpenedFromTheLibraryBeforePlayingATrack() {
        fun queueButton() = ui.onNodeWithContentDescription("Ouvrir la file d’attente")
        ui.onNodeWithText("Musiques").assertIsDisplayed()
        queueButton().assertIsDisplayed().performClick()
        ui.onNodeWithText("File d’attente").assertIsDisplayed()
        ui.onNodeWithText("File vide").assertIsDisplayed()
        ui.onNodeWithContentDescription("Bibliothèque").performClick()
        ui.onNodeWithText("Musiques").assertIsDisplayed()
        queueButton().assertIsDisplayed()
    }
}
