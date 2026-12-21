package app.local.audiobook

import org.junit.Assert.*
import org.junit.Test

class LibraryStateTest {
    private val book = AudioBook("book", "Atlas", "Alice", null, 60_000, emptyList(), false)
    private val previous = LibraryState(listOf(book), book.id, "Erreur précédente")

    @Test fun refreshResolvesSelectionByIdWithoutResettingNavigationOrImportMessage() {
        val updated = book.copy(position = 40_000, missing = true)
        assertEquals(updated, previous.refreshed(listOf(updated)).selectedBook)
        val absent = previous.refreshed(emptyList())
        assertNull(absent.selectedBook)
        assertEquals(book, absent.refreshed(listOf(book)).selectedBook)
        assertNull(previous.select(null).selectedBook)
        assertEquals("Erreur précédente", absent.importMessage)
    }

    @Test fun rescanningPreservesProgressAndManualBooksWithoutDuplicates() {
        val listening = book.copy(position = 45_000)
        val manual = book.copy(id = "manual")
        val discovered = book.copy(id = "discovered")
        val merged = mergeDiscoveredBooks(listOf(listening, manual), listOf(book, discovered, discovered))
        assertEquals(listOf(listening, manual, discovered), merged)
        assertEquals(merged, mergeDiscoveredBooks(merged, listOf(book, discovered)))
    }

    @Test fun cancellationLeavesStateUntouchedAndNeverRunsTheImport() {
        val outcome = importSelection<String>(null) { error("Import must not run") }
        assertSame(previous, previous.afterImport(outcome))
    }

    @Test fun successfulImportUpdatesBooksAndClearsTheErrorWithoutChangingSelection() {
        val imported = book.copy(id = "other")
        val result = previous.afterImport(importSelection("other") { id ->
            assertEquals(imported.id, id)
            listOf(book, imported)
        })
        assertEquals(listOf(book, imported), result.books)
        assertEquals(book, result.selectedBook)
        assertNull(result.importMessage)
    }

    @Test fun failurePreservesBooksAndSelectionAndUsesOriginalMessageOrFallback() {
        val denied = previous.afterImport(importSelection("uri") { throw SecurityException("Accès refusé") })
        assertEquals(previous.copy(importMessage = "Accès refusé"), denied)
        val missingMessage = previous.afterImport(importSelection("uri") { throw IllegalStateException() })
        assertEquals(previous.copy(importMessage = "Import impossible"), missingMessage)
    }
}
