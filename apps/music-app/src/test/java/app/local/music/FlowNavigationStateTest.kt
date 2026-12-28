package app.local.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlowNavigationStateTest {
    @Test fun activeReaderRequestOverridesBrowseSelectionUntilClosed() {
        val navigation = FlowNavigationState()
        val selected = AudiobookBook("selected", "Selected", "", null, emptyList())
        val active = selected.copy(id = "active")
        val books = listOf(selected, active)
        navigation.selectBook(selected.id)
        assertEquals(selected, navigation.readerBook(books, active, showActive = false))
        assertEquals(active, navigation.readerBook(books, active, showActive = true))
        assertNull(navigation.readerBook(books, null, showActive = true))
        navigation.closeBook()
        assertNull(navigation.readerBook(books, active, showActive = false))
    }

    @Test fun changingTabsClosesBrowseSelectionButPreservesFilter() {
        val navigation = FlowNavigationState()
        val book = AudiobookBook("book", "Book", "", null, emptyList())
        assertEquals(FlowSection.MUSIC, navigation.section)
        navigation.selectSection(FlowSection.AUDIOBOOKS)
        navigation.toggleFilter(AudiobookStatus.IN_PROGRESS)
        navigation.selectBook(book.id)
        navigation.selectSection(FlowSection.MUSIC)
        assertEquals(FlowSection.MUSIC, navigation.section)
        assertNull(navigation.readerBook(listOf(book), null, showActive = false))
        assertEquals(AudiobookStatus.IN_PROGRESS, navigation.statusFilter)
        navigation.toggleFilter(AudiobookStatus.IN_PROGRESS)
        assertNull(navigation.statusFilter)
    }
}
