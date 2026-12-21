package app.local.audiobook

internal data class LibraryScan(val name: String, val books: List<AudioBook>)

// A rescan only adds books. Existing records keep their progress and manual imports.
internal fun mergeDiscoveredBooks(saved: List<AudioBook>, found: List<AudioBook>): List<AudioBook> =
    (saved + found).distinctBy(AudioBook::id)

internal fun mergeBookAvailability(saved: List<AudioBook>, checked: List<AudioBook>): List<AudioBook> {
    val byId = checked.associateBy(AudioBook::id)
    return saved.map { book ->
        val result = byId[book.id]
        if (result != null && result.tracks == book.tracks && result.missing != book.missing) {
            book.copy(missing = result.missing)
        } else book
    }
}

internal data class LibraryState(
    val books: List<AudioBook>,
    val selectedId: String? = null,
    val importMessage: String? = null,
) {
    val selectedBook: AudioBook? get() = books.firstOrNull { it.id == selectedId }

    fun select(id: String?) = copy(selectedId = id)

    fun refreshed(books: List<AudioBook>) = copy(books = books)

    fun withPosition(id: String, position: Long) = copy(books = books.map { book ->
        if (book.id == id) book.copy(position = position) else book
    })

    fun afterImport(outcome: LibraryImportOutcome): LibraryState = when (outcome) {
        LibraryImportOutcome.Cancelled -> this
        is LibraryImportOutcome.Imported -> copy(books = outcome.books, importMessage = null)
        is LibraryImportOutcome.Failed -> copy(importMessage = outcome.message)
    }
}

internal sealed interface LibraryImportOutcome {
    data object Cancelled : LibraryImportOutcome
    data class Imported(val books: List<AudioBook>) : LibraryImportOutcome
    data class Failed(val message: String) : LibraryImportOutcome
}

/** The caller owns picker, permission and catalog effects; cancellation never invokes them. */
internal fun <Selection : Any> importSelection(
    selection: Selection?,
    importAndRefresh: (Selection) -> List<AudioBook>,
): LibraryImportOutcome {
    if (selection == null) return LibraryImportOutcome.Cancelled
    return try {
        LibraryImportOutcome.Imported(importAndRefresh(selection))
    } catch (failure: Exception) {
        LibraryImportOutcome.Failed(failure.message ?: "Import impossible")
    }
}
