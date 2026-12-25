package app.local.music

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class MusicIndexStoreTest {
    @Test fun indexSurvivesReopeningAndReplacesRemovedDocuments() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "music-index-test-${UUID.randomUUID()}.db"
        val a = IndexedTrack(MusicDocument("a", "A.mp3", 100, 200), TrackTags("Title", "Artist", 5000))
        val b = IndexedTrack(MusicDocument("b", "B.mp3", null, null), null)
        try {
            MusicIndexStore(context, name).use { it.replace(listOf(b, a)) }
            MusicIndexStore(context, name).use {
                assertEquals(listOf(a, b), it.read())
                it.replace(listOf(b))
            }
            MusicIndexStore(context, name).use { assertEquals(listOf(b), it.read()) }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
