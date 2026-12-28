package app.local.music

import android.content.ContentResolver
import android.content.Context
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.media.MediaMetadataRetriever
import java.io.IOException
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document

internal data class Track(val name: String, val uri: Uri, val title: String = displayTrackTitle(name),
    val artist: String? = null, val durationMs: Long = 0, val addedAt: Long? = null)

internal fun isMusicFolder(uri: Uri): Boolean =
    uri.authority == "com.android.externalstorage.documents" && DocumentsContract.isTreeUri(uri) &&
        DocumentsContract.getTreeDocumentId(uri) == "primary:Music"

internal fun listMusicDocuments(resolver: ContentResolver, tree: Uri): List<MusicDocument> {
    require(isMusicFolder(tree))
    val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val projection = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
        Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED)
    return resolver.query(children, projection, null, null, null)?.use { cursor ->
        val size = cursor.getColumnIndex(Document.COLUMN_SIZE)
        val modified = cursor.getColumnIndex(Document.COLUMN_LAST_MODIFIED)
        fun optionalLong(index: Int) = if (index < 0 || cursor.isNull(index)) null else cursor.getLong(index)
        buildList {
            while (cursor.moveToNext()) {
                val name = cursor.getString(1) ?: continue
                if (isTrack(name, cursor.getString(2) == Document.MIME_TYPE_DIR)) {
                    add(MusicDocument(cursor.getString(0), name, optionalLong(size), optionalLong(modified)))
                }
            }
        }
    } ?: throw IOException("No result from Music document provider")
}

internal fun IndexedTrack.toTrack(tree: Uri): Track = Track(document.name, document.uriIn(tree),
    displayTrackTitle(tags?.title ?: document.name), tags?.artist, tags?.durationMs ?: 0, addedAt)

private fun MusicDocument.uriIn(tree: Uri): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)

internal fun MusicDocument.readAndroidAddedAt(context: Context, resolver: ContentResolver, tree: Uri): Long? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    return readMediaStoreAddedAt(context, resolver, tree)
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
private fun MusicDocument.readMediaStoreAddedAt(context: Context, resolver: ContentResolver, tree: Uri): Long? =
    withOptionalMediaStoreDate { resolver.queryAddedAtSeconds(MediaStore.getMediaUri(context, uriIn(tree))) }

internal fun withOptionalMediaStoreDate(lookup: () -> Long?): Long? = try {
    lookup()
} catch (_: SecurityException) { null }
  catch (_: IllegalArgumentException) { null }
  catch (_: IllegalStateException) { null } // The document can disappear between listing and lookup.
  catch (_: SQLiteException) { null }

private fun ContentResolver.queryAddedAtSeconds(media: Uri?): Long? {
    if (media == null) return null
    return query(media, arrayOf(MediaStore.MediaColumns.DATE_ADDED), null, null, null)?.use { it.readAddedAtSeconds() }
}

// MediaStore timestamps are Unix seconds; there is no fallback to file modification time.
private fun android.database.Cursor.readAddedAtSeconds(): Long? =
    if (moveToFirst() && !isNull(0)) getLong(0).takeIf { it > 0 } else null

internal fun MusicDocument.readTags(resolver: ContentResolver, tree: Uri): TrackTags? {
    val reader = MediaMetadataRetriever()
    return try {
        resolver.openFileDescriptor(uriIn(tree), "r")?.use { file ->
            reader.setDataSource(file.fileDescriptor)
            TrackTags(
                cleanTrackTag(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)) ?: name,
                cleanTrackTag(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)),
                trackDuration(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)),
            )
        }
    } catch (denied: SecurityException) { throw denied }
      catch (_: IOException) { null }
      catch (_: RuntimeException) { null }
    finally { runCatching { reader.release() } }
}

internal fun cleanTrackTag(value: String?): String? = value?.trim()?.takeIf { it.isNotEmpty() }

internal fun trackDuration(value: String?): Long = value?.toLongOrNull()?.coerceAtLeast(0) ?: 0
