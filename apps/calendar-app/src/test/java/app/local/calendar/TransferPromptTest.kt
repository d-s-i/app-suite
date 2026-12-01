package app.local.calendar

import org.junit.Assert.*
import org.junit.Test

class TransferPromptTest {
    @Test fun replacementRequiresRecoveryAndIsHiddenWhileBusyOrShowingAnError() {
        assertNull(transferPrompt(false, null, false, false))
        val warning = transferPrompt(false, null, true, false)!!
        assertTrue(warning.text.contains("not merge"))
        assertEquals(listOf(TransferAction.Recover, TransferAction.Cancel), warning.actions)
        assertEquals(listOf(TransferAction.Replace, TransferAction.Cancel), transferPrompt(false, null, true, true)!!.actions)
        assertEquals(listOf(TransferAction.Dismiss), transferPrompt(false, "Write failed", true, true)!!.actions)
        assertTrue(transferPrompt(true, "Write failed", true, true)!!.actions.isEmpty())
    }
}
