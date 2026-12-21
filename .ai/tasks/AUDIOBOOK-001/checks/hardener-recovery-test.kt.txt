package app.local.audiobook.acceptance

import android.app.NotificationManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import app.local.audiobook.BookCatalog
import app.local.audiobook.PlaybackService
import org.junit.Assert.*
import org.junit.Test

class PlaybackRecoveryTest : AudiobookSteps() {
    @Test fun failedStartStopsServiceAndKeepsUnavailableBookAtItsSavedPosition() {
        prepareFixtureFile("Voyage.m4a")
        val activity = ui.activity
        val catalog = BookCatalog(activity)
        val prefs = activity.getSharedPreferences("library", 0)
        val notifications = activity.getSystemService(NotificationManager::class.java)
        tag("book-Voyage.m4a").performClick()
        tag("progress").performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(60_000f)) }
        ui.waitUntil(10_000) { catalog.all().single().position == 60_000L }
        tag("play-pause").performClick()
        ui.waitUntil(10_000) { PlaybackService.playing.value && notifications.activeNotifications.any { it.id == 1001 } }
        val speed = catalog.speed
        try {
            // Fault injection into the dedicated test app only. Media3 rejects nonpositive speeds.
            assertTrue(prefs.edit().putFloat("speed", -1f).commit())
            ui.runOnIdle { PlaybackService.send(activity, "speed") }
            ui.waitUntil(10_000) { PlaybackService.activeBook.value == null }
            assertFalse(PlaybackService.playing.value)
            ui.waitUntil(10_000) { notifications.activeNotifications.none { it.id == 1001 } }
            val book = catalog.all().single()
            assertEquals("Recovery must preserve the saved position", 60_000L, book.position)
            assertTrue("The stopped service must leave the book marked unavailable", book.missing)
        } finally {
            catalog.speed = speed
        }
    }
}
