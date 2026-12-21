package app.local.audiobook

import android.content.Context
import android.content.SharedPreferences
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import org.json.JSONArray
import org.json.JSONObject

data class AudioTrack(val name: String, val uri: String, val duration: Long)
data class AudioBook(
    val id: String, val title: String, val author: String, val coverUri: String?,
    val duration: Long, val tracks: List<AudioTrack>, val folder: Boolean, val position: Long = 0,
    val missing: Boolean = false
)

class BookCatalog(private val context: Context) {
    private val prefs = context.getSharedPreferences("library", Context.MODE_PRIVATE)
    var speed: Float
        get() = prefs.getFloat("speed", 1f)
        set(value) { require(value in SPEEDS); prefs.edit().putFloat("speed", value).apply() }

    private val progressPrefix = "position:"

    internal fun savedPosition(book: AudioBook): Long = prefs.getLong(progressPrefix + book.id, book.position)

    internal fun savePosition(id: String, position: Long) {
        prefs.edit().putLong(progressPrefix + id, position).apply()
    }

    internal fun observe(onBooks: () -> Unit, onPosition: (String, Long) -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when {
                key == null || key == "books" -> onBooks()
                key.startsWith(progressPrefix) && prefs.contains(key) ->
                    onPosition(key.removePrefix(progressPrefix), prefs.getLong(key, 0))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun all(): List<AudioBook> {
        val data = JSONArray(prefs.getString("books", "[]"))
        return (0 until data.length()).map { i ->
            val b = data.getJSONObject(i)
            val tracks = b.getJSONArray("tracks")
            AudioBook(b.getString("id"), b.getString("title"), b.getString("author"),
                b.optString("coverUri").ifBlank { null }, b.getLong("duration"),
                (0 until tracks.length()).map { j -> tracks.getJSONObject(j).let {
                    AudioTrack(it.getString("name"), it.getString("uri"), it.getLong("duration"))
                } }, b.getBoolean("folder"), prefs.getLong(progressPrefix + b.getString("id"), b.optLong("position")),
                b.optBoolean("missing"))
        }
    }

    fun save(book: AudioBook) {
        savePosition(book.id, book.position)
        saveBooks(all().filterNot { it.id == book.id } + book)
    }

    private fun saveBooks(books: List<AudioBook>) {
        val data = JSONArray()
        books.forEach { b ->
            val tracks = JSONArray()
            b.tracks.forEach { t -> tracks.put(JSONObject().put("name", t.name).put("uri", t.uri).put("duration", t.duration)) }
            data.put(JSONObject().put("id", b.id).put("title", b.title).put("author", b.author)
                .put("coverUri", b.coverUri ?: "").put("duration", b.duration).put("folder", b.folder)
                .put("position", b.position).put("missing", b.missing).put("tracks", tracks))
        }
        prefs.edit().putString("books", data.toString()).apply()
    }

    internal fun checkAvailability(book: AudioBook): AudioBook {
        val missing = book.tracks.any { t ->
            val available = try {
                context.contentResolver.openFileDescriptor(Uri.parse(t.uri), "r")?.use { true } ?: false
            } catch (_: Exception) { false }
            !available
        }
        return book.copy(missing = missing)
    }

    // Merge on the main thread after probing a snapshot on IO. Never overwrite newer progress.
    internal fun saveAvailability(checked: List<AudioBook>) {
        val saved = all()
        val updated = mergeBookAvailability(saved, checked)
        if (updated != saved) saveBooks(updated)
    }

    internal fun availableBook(id: String): AudioBook? {
        val saved = all()
        val book = saved.firstOrNull { it.id == id } ?: return null
        val checked = checkAvailability(book)
        if (checked.missing != book.missing) saveBooks(mergeBookAvailability(saved, listOf(checked)))
        return checked.takeUnless(AudioBook::missing)
    }

    private fun metadata(uri: Uri, name: String): Pair<AudioTrack, Triple<String?, String?, Boolean>> {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val author = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            return AudioTrack(name, uri.toString(), duration) to Triple(title, author, retriever.embeddedPicture != null)
        } finally { retriever.release() }
    }

    fun importFile(uri: Uri): AudioBook {
        val name = displayName(uri)
        require(folderTracks(listOf(TrackCandidate(name, false))).isNotEmpty()) { "MP3/M4A uniquement" }
        val (track, info) = metadata(uri, name)
        return AudioBook(uri.toString(), displayTitle(info.first, name), displayAuthor(info.second),
            if (info.third) uri.toString() else null, track.duration, listOf(track), false).also(::save)
    }

    val libraryFolder: Uri? get() = prefs.getString("libraryFolder", null)?.let(Uri::parse)
    val libraryFolderName: String? get() = prefs.getString("libraryFolderName", null)

    internal fun scanLibrary(root: Uri, knownIds: Set<String>): LibraryScan {
        val rootId = DocumentsContract.getTreeDocumentId(root)
        val rootName = displayName(DocumentsContract.buildDocumentUriUsingTree(root, rootId))
        val authority = requireNotNull(root.authority)
        val books = directChildren(root, rootId).filter { it.directory }.mapNotNull { child ->
            // Match the ID used if the user picks this same book folder manually.
            val id = DocumentsContract.buildTreeDocumentUri(authority, child.id).toString()
            if (id in knownIds) null else readFolder(root, child.id, id, child.name)
        }
        return LibraryScan(rootName, books)
    }

    internal fun saveLibraryScan(root: Uri, scan: LibraryScan) {
        val saved = all()
        val merged = mergeDiscoveredBooks(saved, scan.books)
        if (merged.size != saved.size) saveBooks(merged)
        prefs.edit().putString("libraryFolder", root.toString()).putString("libraryFolderName", scan.name).apply()
    }

    fun importFolder(uri: Uri): AudioBook {
        val id = DocumentsContract.getTreeDocumentId(uri)
        val name = displayName(DocumentsContract.buildDocumentUriUsingTree(uri, id))
        return requireNotNull(readFolder(uri, id, uri.toString(), name)) { "Aucune piste MP3/M4A" }.also(::save)
    }

    private data class ChildDocument(val id: String, val name: String, val directory: Boolean)

    private fun directChildren(uri: Uri, parent: String): List<ChildDocument> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(uri, parent)
        val entries = mutableListOf<ChildDocument>()
        context.contentResolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE), null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                entries += ChildDocument(cursor.getString(0), cursor.getString(1),
                    cursor.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR)
            }
        } ?: error("Dossier inaccessible")
        return entries
    }

    private fun readFolder(uri: Uri, parent: String, id: String, name: String): AudioBook? {
        val candidates = directChildren(uri, parent).filter { isAudioTrack(it.name, it.directory) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        if (candidates.isEmpty()) return null
        val tracks = candidates.map { child ->
            metadata(DocumentsContract.buildDocumentUriUsingTree(uri, child.id), child.name).first
        }
        return AudioBook(id, name, "Auteur inconnu", null, tracks.sumOf { it.duration }, tracks, true)
    }

    private fun displayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) return it.getString(0)
        }
        return uri.lastPathSegment ?: "Livre audio"
    }
}
