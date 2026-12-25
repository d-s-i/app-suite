package app.local.music

import android.content.Context
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class MusicIndexStoreTest {
    @Test fun upgradeKeepsCachedMetadataWithoutInventingAnAdditionDate() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "music-index-v1-${UUID.randomUUID()}.db"
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                db.execSQL("CREATE TABLE tracks (document_id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, " +
                    "size INTEGER, modified INTEGER, title TEXT, artist TEXT, duration INTEGER, sort_name TEXT NOT NULL)")
                db.execSQL("INSERT INTO tracks VALUES ('a', 'A.mp3', 100, 200, 'Title', 'Artist', 5000, 'a.mp3')")
                db.version = 1
            }
            val expected = IndexedTrack(MusicDocument("a", "A.mp3", 100, 200), TrackTags("Title", "Artist", 5000))
            MusicIndexStore(context, name).use { assertEquals(listOf(expected), it.read()) }
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                db.execSQL("UPDATE tracks SET added_at = 1760000000000")
                db.version = 2
            }
            MusicIndexStore(context, name).use { assertEquals(listOf(expected), it.read()) }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test fun dateSortUsesFirstSeenDateAndLeavesUnknownDatesAtTheEnd() {
        val recent = Track("A.mp3", Uri.parse("file:///A.mp3"), addedAt = 200L)
        val old = Track("Z.mp3", Uri.parse("file:///Z.mp3"), addedAt = 100L)
        val unknown = Track("B.mp3", Uri.parse("file:///B.mp3"))
        val tracks = listOf(unknown, recent, old)
        assertEquals(listOf(recent, old, unknown), LibrarySort.ADDED_NEWEST.order(tracks))
        assertEquals(listOf(old, recent, unknown), LibrarySort.ADDED_OLDEST.order(tracks))
    }

    @Test fun indexSurvivesReopeningAndReplacesRemovedDocuments() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "music-index-test-${UUID.randomUUID()}.db"
        val a = IndexedTrack(MusicDocument("a", "A.mp3", 100, 200), TrackTags("Title", "Artist", 5000), 300L)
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
