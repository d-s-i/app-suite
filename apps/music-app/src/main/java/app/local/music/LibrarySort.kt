package app.local.music

import android.content.Context
import java.text.Collator

internal enum class LibrarySort(val label: String) {
    TITLE_ASC("Titre A–Z"),
    TITLE_DESC("Titre Z–A"),
    ARTIST("Artiste"),
    ADDED_NEWEST("Ajouts récents"),
    ADDED_OLDEST("Ajouts anciens");

    fun order(tracks: List<Track>): List<Track> {
        val text = Collator.getInstance().apply { strength = Collator.SECONDARY }
        val title = compareBy<Track, String>(text) { it.title }
        val order = when (this) {
            TITLE_ASC -> title
            TITLE_DESC -> title.reversed()
            ARTIST -> compareBy<Track> { it.artist.isNullOrBlank() }
                .thenBy(text) { it.artist.orEmpty() }.then(title)
            else -> compareAddedDates(newestFirst = this == ADDED_NEWEST).then(title)
        }
        return tracks.sortedWith(order.thenBy { it.name }.thenBy { it.uri.toString() })
    }
}

private fun compareAddedDates(newestFirst: Boolean): Comparator<Track> {
    val dates = if (newestFirst) reverseOrder<Long>() else naturalOrder<Long>()
    return compareBy<Track, Long?>(nullsLast(dates)) { it.addedAt }
}

internal class LibrarySortPreference(context: Context) {
    private val preferences = context.getSharedPreferences("music-library", Context.MODE_PRIVATE)

    fun load(): LibrarySort = LibrarySort.entries.firstOrNull { it.name == preferences.getString(KEY, null) }
        ?: LibrarySort.TITLE_ASC

    fun save(sort: LibrarySort) { preferences.edit().putString(KEY, sort.name).apply() }

    private companion object { const val KEY = "sort-order" }
}
