package app.local.audiobook

import androidx.annotation.OptIn as AndroidXOptIn
import androidx.media3.common.Label
import androidx.media3.common.Metadata
import androidx.media3.extractor.metadata.Chapter
import org.junit.Assert.assertEquals
import org.junit.Test

@AndroidXOptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
class ChapterMetadataTest {
    private fun chapter(start: Long, name: String?, hidden: Boolean = false): Chapter = object : Chapter {
        override fun getStartTimeMs() = start
        override fun getEndTimeMs() = start + 1_000
        override fun isHidden() = hidden
        override fun getTitle() = name?.let { Label(null, it) }
    }

    @Test fun keepsFirstVisibleNamedChapterAtEachNonnegativeStartAndSortsByTime() {
        val metadata = Metadata(
            object : Metadata.Entry {},
            chapter(30_000, "End"),
            chapter(5_000, "Hidden", hidden = true),
            chapter(-1, "Invalid"),
            chapter(3_000, null),
            chapter(4_000, "  "),
            chapter(0, "Start"),
            chapter(30_000, "Duplicate"),
        )
        assertEquals(listOf(EmbeddedChapter("Start", 0), EmbeddedChapter("End", 30_000)), embeddedChapters(metadata))
    }
}
