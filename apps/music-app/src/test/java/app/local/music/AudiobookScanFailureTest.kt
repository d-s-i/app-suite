package app.local.music

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Test

class AudiobookScanFailureTest {
    @Test fun revokedPermissionReportsAccessDenied() {
        assertEquals("Accès au dossier Audiobooks refusé.", scanFailureMessage(SecurityException()))
    }

    @Test fun ioFailureReportsThatRefreshFailed() {
        assertEquals("Impossible d’actualiser le dossier Audiobooks.", scanFailureMessage(IOException()))
    }
}
