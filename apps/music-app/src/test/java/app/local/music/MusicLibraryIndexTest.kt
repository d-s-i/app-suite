package app.local.music

import org.junit.Assert.*
import org.junit.Test

class MusicLibraryIndexTest {
    private val a = MusicDocument("a", "A.mp3", 10, 100)
    private val b = MusicDocument("b", "B.mp3", 10, 100)
    private val c = MusicDocument("c", "C.mp3", 10, 100)
    private val tags = TrackTags("Known title", "Artist", 10)

    @Test fun reusesUnchangedTagsReadsNewAndChangedDocumentsAndDropsDeletedOnes() {
        val removed = MusicDocument("d", "D.mp3", 10, 100)
        val changed = b.copy(modified = 200)
        val reads = mutableListOf<MusicDocument>()
        val result = reconcileMusicIndex(listOf(c, changed, a), listOf(a, b, removed).map { IndexedTrack(it, tags, 50L) },
            readAddedAt = { if (it.id == "a") null else 100L }) {
            reads += it
            tags.copy(title = it.name)
        }
        assertEquals(listOf(changed, c), reads)
        assertEquals(listOf(IndexedTrack(a, tags), IndexedTrack(changed, tags.copy(title = b.name), 100L),
            IndexedTrack(c, tags.copy(title = c.name), 100L)), result)
    }

    @Test fun retriesMissingTagsOrIncompleteFileVersionAndDetectsSizeChanges() {
        val missingStamp = b.copy(size = null)
        val resized = c.copy(size = 99)
        val reads = mutableListOf<MusicDocument>()
        val result = reconcileMusicIndex(listOf(a, missingStamp, resized),
            listOf(IndexedTrack(a, null), IndexedTrack(missingStamp, tags), IndexedTrack(c, tags)), readAddedAt = { null }) {
            reads += it
            if (it == a) null else tags
        }
        assertEquals(listOf(a, missingStamp, resized), reads)
        assertNull(result.first().tags)
        assertTrue(result.all { it.addedAt == null })
    }

    @Test fun changingTagsDoesNotChangeThePlaybackAnchor() {
        val transport = MusicTransport<IndexedTrack> { it.document.id }
        val original = IndexedTrack(b, tags)
        val edited = original.copy(tags = tags.copy(title = "New title"))
        val next = IndexedTrack(c, tags)
        assertEquals(TransportCommand.Load(original), transport.select(original, null, false, false, false))
        assertEquals(TransportCommand.None, transport.select(edited, original, true, true, false))
        assertEquals(TransportCommand.Load(next), transport.advance(original, true,
            listOf(IndexedTrack(a, tags), edited, next), PlaybackMode.NEXT, false, true))
    }
}
