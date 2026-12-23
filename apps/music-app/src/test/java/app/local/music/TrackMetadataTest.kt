package app.local.music

import org.junit.Assert.*
import org.junit.Test

class TrackMetadataTest {
    @Test fun absentOrBlankTagsAreNotDisplayedAsMetadata() {
        assertNull(cleanTrackTag(null))
        assertNull(cleanTrackTag(" \t "))
        assertEquals("An artist", cleanTrackTag(" An artist "))
    }

    @Test fun missingMalformedAndNegativeDurationsDoNotCountTowardLibraryLength() {
        assertEquals(0L, trackDuration(null))
        assertEquals(0L, trackDuration("unknown"))
        assertEquals(0L, trackDuration("-500"))
        assertEquals(8000L, trackDuration("8000"))
    }
}
