package app.local.music

import android.app.Activity
import android.net.Uri
import android.provider.DocumentsContract
import org.junit.Assert.*
import org.junit.Test

class FolderChoiceTest {
    private val music = DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents", "primary:Music")

    @Test fun cancellationAndMissingDataDoNotRequestAccess() {
        fun unexpectedGrant(uri: Uri): Unit = throw AssertionError("Unexpected grant: $uri")
        assertEquals(FolderChoice.Cancelled, acceptFolder(Activity.RESULT_CANCELED, music, ::unexpectedGrant))
        assertEquals(FolderChoice.Cancelled, acceptFolder(Activity.RESULT_OK, null, ::unexpectedGrant))
    }

    @Test fun aSubfolderIsRejectedWithoutRequestingAccess() {
        val album = DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents", "primary:Music/Album")
        val choice = acceptFolder(Activity.RESULT_OK, album) { throw AssertionError("Unexpected grant: $it") }
        assertEquals(FolderChoice.Rejected("Choisis le dossier Music de l’appareil."), choice)
    }

    @Test fun validRootIsAcceptedOnlyAfterItsReadGrantIsPersisted() {
        val grants = mutableListOf<Uri>()
        assertEquals(FolderChoice.Accepted(music), acceptFolder(Activity.RESULT_OK, music) { grants.add(it) })
        assertEquals(listOf(music), grants)
        assertEquals(FolderChoice.Rejected("Accès au dossier refusé."),
            acceptFolder(Activity.RESULT_OK, music) { throw SecurityException("Missing grant") })
    }
}
