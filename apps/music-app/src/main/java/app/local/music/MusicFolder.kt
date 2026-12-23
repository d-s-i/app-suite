package app.local.music

import android.content.ContentResolver
import android.net.Uri
import android.media.MediaMetadataRetriever
import java.io.IOException
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document

internal data class Track(val name: String, val uri: Uri, val title: String = name,
    val artist: String? = null, val durationMs: Long = 0)

internal fun isMusicFolder(uri: Uri): Boolean =
    uri.authority == "com.android.externalstorage.documents" && DocumentsContract.isTreeUri(uri) &&
        DocumentsContract.getTreeDocumentId(uri) == "primary:Music"

internal fun readMusicFolder(resolver: ContentResolver, tree: Uri): List<Track> {
    require(isMusicFolder(tree))
    val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
    val projection = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
    return resolver.query(children, projection, null, null, null)?.use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                val name = cursor.getString(1) ?: continue
                if (isTrack(name, cursor.getString(2) == Document.MIME_TYPE_DIR)) {
                    add(Track(name, DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0))))
                }
            }
        }.sortedBy { it.name.lowercase(java.util.Locale.ROOT) }
    }?.map { it.withMetadata(resolver) } ?: emptyList()
}

private fun Track.withMetadata(resolver: ContentResolver): Track {
    val reader = MediaMetadataRetriever()
    return try {
        resolver.openFileDescriptor(uri, "r")?.use { file ->
            reader.setDataSource(file.fileDescriptor)
            copy(
                title = cleanTrackTag(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)) ?: name,
                artist = cleanTrackTag(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)),
                durationMs = trackDuration(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)),
            )
        } ?: this
    } catch (_: IOException) { this }
      catch (_: RuntimeException) { this }
    finally { runCatching { reader.release() } }
}

internal fun cleanTrackTag(value: String?): String? = value?.trim()?.takeIf { it.isNotEmpty() }

internal fun trackDuration(value: String?): Long = value?.toLongOrNull()?.coerceAtLeast(0) ?: 0
