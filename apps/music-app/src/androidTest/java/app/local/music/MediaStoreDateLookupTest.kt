package app.local.music

import android.database.sqlite.SQLiteException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class MediaStoreDateLookupTest {
    @Test fun missingOrInaccessibleDatesDoNotPreventIndexing() {
        assertEquals(123L, withOptionalMediaStoreDate { 123L })
        assertNull(withOptionalMediaStoreDate { null })
        for (error in listOf(SecurityException(), IllegalArgumentException(), IllegalStateException(), SQLiteException())) {
            assertNull(error.javaClass.simpleName, withOptionalMediaStoreDate { throw error })
        }
    }

    @Test fun unexpectedErrorsAreNotSwallowed() {
        val error = UnsupportedOperationException("unexpected provider failure")
        val result = runCatching { withOptionalMediaStoreDate { throw error } }
        assertSame(error, result.exceptionOrNull())
    }
}
