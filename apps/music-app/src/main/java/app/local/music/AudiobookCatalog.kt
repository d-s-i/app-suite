package app.local.music

import android.content.Context
import android.content.SharedPreferences
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/** Flow-owned folder index and per-book resume state. No Audiobook app-private data is read. */
internal fun isAudiobooksRoot(uri: Uri): Boolean = try {
    uri.authority == "com.android.externalstorage.documents" && DocumentsContract.isTreeUri(uri) &&
        DocumentsContract.getTreeDocumentId(uri) == "primary:Audiobooks"
} catch (_: IllegalArgumentException) { false }

internal class AudiobookCatalog(private val context: Context) {
    private val preferences: SharedPreferences = context.getSharedPreferences("flow-audiobooks", Context.MODE_PRIVATE)

    val rootUri: Uri? get() = preferences.getString(ROOT_URI, null)?.let(Uri::parse)
    val rootName: String? get() = preferences.getString(ROOT_NAME, null)
    fun rememberRoot(root: Uri) { preferences.edit().putString(ROOT_URI, root.toString()).apply() }
    var speed: Float
        get() = preferences.getFloat(SPEED, 1f).takeIf(::isAudiobookSpeed) ?: 1f
        set(value) {
            require(isAudiobookSpeed(value))
            preferences.edit().putFloat(SPEED, value).apply()
        }

    fun all(): List<AudiobookBook> {
        val json = JSONArray(preferences.getString(BOOKS, "[]"))
        return (0 until json.length()).map { index -> json.getJSONObject(index).toBook() }
    }

    fun progress(bookId: String): BookProgress? = preferences.getString(progressKey(bookId), null)?.let { encoded ->
        runCatching {
            JSONObject(encoded).let { value ->
                BookProgress(value.getBoolean("started"), value.optString("trackId").ifBlank { null },
                    value.optLong("trackPositionMs").coerceAtLeast(0))
            }
        }.getOrNull()
    }

    fun saveProgress(bookId: String, progress: BookProgress) {
        preferences.edit().putString(progressKey(bookId), JSONObject().put("started", progress.started)
            .put("trackId", progress.trackId ?: "").put("trackPositionMs", progress.trackPositionMs.coerceAtLeast(0)).toString())
            .apply()
    }

    internal fun scanLibrary(root: Uri, previous: List<AudiobookBook> = all()): LibraryScanResult {
        val rootId = DocumentsContract.getTreeDocumentId(root)
        val rootName = displayName(root, rootId)
        val children = listDocuments(root, rootId)
        val folders = children.filter(AudiobookDocument::directory)
        val found = folders.mapNotNull { folder ->
            val old = previous.firstOrNull { it.id == folder.id }
            val tracks = refreshAudiobookTracks(folder.id, listDocuments(root, folder.id), old?.tracks.orEmpty()) { document ->
                readMetadata(root, document)
            }
            if (tracks.isEmpty()) return@mapNotNull null
            val artist = tracks.firstNotNullOfOrNull { cleanTrackTag(it.artist) } ?: old?.author ?: "Auteur inconnu"
            val cover = tracks.firstNotNullOfOrNull { it.coverUri } ?: old?.coverUri
            AudiobookBook(folder.id, folder.name, artist, cover, tracks)
        }
        val foundIds = found.mapTo(HashSet(), AudiobookBook::id)
        return LibraryScanResult(rootName, (found + previous.filterNot { it.id in foundIds })
            .distinctBy(AudiobookBook::id)
            .sortedWith(compareBy<AudiobookBook, String>(String.CASE_INSENSITIVE_ORDER) { it.title }.thenBy { it.id }))
    }

    fun saveLibraryScan(root: Uri, scan: LibraryScanResult) {
        val stored = JSONArray()
        scan.books.forEach { stored.put(it.toJson()) }
        preferences.edit().putString(ROOT_URI, root.toString()).putString(ROOT_NAME, scan.name)
            .putString(BOOKS, stored.toString()).apply()
    }

    private fun listDocuments(tree: Uri, parentId: String): List<AudiobookDocument> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val projection = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
            Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED)
        return context.contentResolver.query(children, projection, null, null, null)?.use { cursor ->
            val sizeIndex = cursor.getColumnIndex(Document.COLUMN_SIZE)
            val modifiedIndex = cursor.getColumnIndex(Document.COLUMN_LAST_MODIFIED)
            fun optionalLong(index: Int) = if (index < 0 || cursor.isNull(index)) null else cursor.getLong(index)
            buildList {
                while (cursor.moveToNext()) {
                    val name = cursor.getString(1) ?: continue
                    add(AudiobookDocument(cursor.getString(0), parentId, name,
                        cursor.getString(2) == Document.MIME_TYPE_DIR, optionalLong(sizeIndex), optionalLong(modifiedIndex)))
                }
            }
        } ?: throw IOException("Dossier Audiobooks inaccessible")
    }

    private fun readMetadata(tree: Uri, document: AudiobookDocument): AudiobookTrackMetadata {
        val uri = DocumentsContract.buildDocumentUriUsingTree(tree, document.id)
        val retriever = MediaMetadataRetriever()
        return try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor -> retriever.setDataSource(descriptor.fileDescriptor) }
                ?: throw IOException("Piste inaccessible")
            retriever.readTrackMetadata(uri)
        } catch (denied: SecurityException) {
            throw denied
        } catch (_: RuntimeException) {
            AudiobookTrackMetadata(0)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun MediaMetadataRetriever.readTrackMetadata(uri: Uri): AudiobookTrackMetadata = AudiobookTrackMetadata(
        durationMs = extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
        title = cleanTrackTag(extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)),
        artist = cleanTrackTag(extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)),
        coverUri = uri.toString().takeIf { embeddedPicture != null },
    )

    private fun displayName(tree: Uri, id: String): String {
        val document = DocumentsContract.buildDocumentUriUsingTree(tree, id)
        return context.contentResolver.query(document, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: id.substringAfter(':').substringAfterLast('/').ifBlank { "Audiobooks" }
    }

    private fun BookTrackRecord.toJson() = JSONObject().put("id", id).put("name", name)
        .putNullableLong("size", size).putNullableLong("modified", modified).put("durationMs", durationMs)
        .put("title", title ?: "").put("artist", artist ?: "").put("coverUri", coverUri ?: "").put("missing", missing)

    private fun JSONObject.toTrack() = BookTrackRecord(getString("id"), getString("name"), optNullableLong("size"),
        optNullableLong("modified"), optLong("durationMs"), optString("title").ifBlank { null },
        optString("artist").ifBlank { null }, optString("coverUri").ifBlank { null }, optBoolean("missing"))

    private fun AudiobookBook.toJson(): JSONObject {
        val tracks = JSONArray()
        this.tracks.forEach { tracks.put(it.toJson()) }
        return JSONObject().put("id", id).put("title", title).put("author", author)
            .put("coverUri", coverUri ?: "").put("tracks", tracks)
    }

    private fun JSONObject.toBook(): AudiobookBook {
        val tracks = getJSONArray("tracks")
        return AudiobookBook(getString("id"), getString("title"), getString("author"),
            optString("coverUri").ifBlank { null }, (0 until tracks.length()).map { tracks.getJSONObject(it).toTrack() })
    }

    private fun JSONObject.putNullableLong(key: String, value: Long?) = if (value == null) put(key, JSONObject.NULL) else put(key, value)
    private fun JSONObject.optNullableLong(key: String): Long? = if (isNull(key)) null else optLong(key)

    private fun progressKey(bookId: String) = "progress:$bookId"

    internal data class LibraryScanResult(val name: String, val books: List<AudiobookBook>)

    private companion object {
        const val BOOKS = "books"
        const val ROOT_URI = "rootUri"
        const val ROOT_NAME = "rootName"
        const val SPEED = "speed"
    }
}
