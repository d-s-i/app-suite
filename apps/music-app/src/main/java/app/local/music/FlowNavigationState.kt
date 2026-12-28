package app.local.music

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal enum class FlowSection { MUSIC, AUDIOBOOKS }

/** Activity-local navigation. The service still owns its request to show the active book. */
internal class FlowNavigationState {
    var section by mutableStateOf(FlowSection.MUSIC)
        private set
    var statusFilter by mutableStateOf<AudiobookStatus?>(null)
        private set
    private var selectedBookId by mutableStateOf<String?>(null)

    fun selectSection(destination: FlowSection) {
        section = destination
        closeBook()
    }

    fun selectBook(id: String) { selectedBookId = id }
    fun closeBook() { selectedBookId = null }
    fun toggleFilter(status: AudiobookStatus?) {
        statusFilter = if (statusFilter == status) null else status
    }

    fun readerBook(books: List<AudiobookBook>, activeBook: AudiobookBook?, showActive: Boolean): AudiobookBook? {
        if (showActive) return activeBook
        return books.firstOrNull { it.id == selectedBookId }
    }
}
