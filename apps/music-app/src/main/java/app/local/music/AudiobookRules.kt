package app.local.music

import java.util.Locale
import kotlin.math.abs

data class AudiobookDocument(
    val id: String,
    val parentId: String,
    val name: String,
    val directory: Boolean,
    val size: Long? = null,
    val modified: Long? = null,
)

internal data class AudiobookFolder(val id: String, val name: String, val tracks: List<AudiobookDocument>)

data class AudiobookBook(val id: String, val title: String, val author: String, val coverUri: String?,
    val tracks: List<BookTrackRecord>) {
    val durationMs: Long get() = audiobookTotalDuration(tracks)
}

internal fun isAudiobookTrack(name: String, directory: Boolean): Boolean {
    if (directory) return false
    val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return extension == "mp3" || extension == "m4a"
}

internal fun groupAudiobookFolders(rootId: String, documents: List<AudiobookDocument>): List<AudiobookFolder> =
    documents.asSequence().filter { it.parentId == rootId && it.directory }
        .mapNotNull { folder ->
            val tracks = documents.asSequence()
                .filter { it.parentId == folder.id && isAudiobookTrack(it.name, it.directory) }
                .sortedWith(compareBy<AudiobookDocument, String>(String.CASE_INSENSITIVE_ORDER) { it.name }.thenBy { it.id })
                .toList()
                .takeIf(List<AudiobookDocument>::isNotEmpty)
            tracks?.let { AudiobookFolder(folder.id, folder.name, it) }
        }
        .sortedWith(compareBy<AudiobookFolder, String>(String.CASE_INSENSITIVE_ORDER) { it.name }.thenBy { it.id })
        .toList()

data class AudiobookTrackMetadata(
    val durationMs: Long,
    val title: String? = null,
    val artist: String? = null,
    val coverUri: String? = null,
)

data class BookTrackRecord(
    val id: String,
    val name: String,
    val size: Long?,
    val modified: Long?,
    val durationMs: Long,
    val title: String? = null,
    val artist: String? = null,
    val coverUri: String? = null,
    val missing: Boolean = false,
)

internal val BookTrackRecord.chapterLabel: String get() = displayTrackTitle(name)

/** Keeps unchanged metadata, refreshes changed/new tracks, and retains missing records for recovery. */
internal fun refreshAudiobookTracks(
    folderId: String,
    discovered: List<AudiobookDocument>,
    previous: List<BookTrackRecord>,
    readMetadata: (AudiobookDocument) -> AudiobookTrackMetadata,
): List<BookTrackRecord> {
    val cached = previous.associateBy(BookTrackRecord::id)
    val found = discovered.asSequence()
        .filter { it.parentId == folderId && isAudiobookTrack(it.name, it.directory) }
        .sortedWith(compareBy<AudiobookDocument, String>(String.CASE_INSENSITIVE_ORDER) { it.name }.thenBy { it.id })
        .map { document ->
            val old = cached[document.id]
            if (old != null && isUnchangedAudioDocument(document, old)) {
                old.copy(name = document.name, missing = false)
            } else {
                val metadata = readMetadata(document)
                BookTrackRecord(document.id, document.name, document.size, document.modified,
                    metadata.durationMs.coerceAtLeast(0), metadata.title, metadata.artist, metadata.coverUri)
            }
        }
        .toList()
    val foundIds = found.mapTo(HashSet(), BookTrackRecord::id)
    val missing = previous.filterNot { it.id in foundIds }.map { it.copy(missing = true) }
    return (found + missing).sortedWith(compareBy<BookTrackRecord, String>(String.CASE_INSENSITIVE_ORDER) { it.name }.thenBy { it.id })
}

private fun isUnchangedAudioDocument(document: AudiobookDocument, old: BookTrackRecord): Boolean =
    document.hasReliableMetadataStamp() && document.size == old.size && document.modified == old.modified &&
        document.name == old.name && !old.missing

// A SAF provider may omit these values or return sentinels. An unknown stamp must always be rescanned.
private fun AudiobookDocument.hasReliableMetadataStamp(): Boolean =
    size != null && size >= 0 && modified != null && modified > 0

data class BookProgress(val started: Boolean, val trackId: String?, val trackPositionMs: Long)
data class BookPlaybackTarget(val trackId: String, val trackPositionMs: Long)
enum class AudiobookStatus { NOT_STARTED, IN_PROGRESS, FINISHED }

internal fun audiobookTotalDuration(tracks: List<BookTrackRecord>): Long = tracks.sumOf { it.durationMs.coerceAtLeast(0) }

internal fun audiobookTotalPosition(tracks: List<BookTrackRecord>, progress: BookProgress?): Long {
    if (tracks.isEmpty() || progress == null) return 0
    val index = tracks.indexOfFirst { it.id == progress.trackId }
    if (index < 0) return 0
    return (tracks.take(index).sumOf { it.durationMs.coerceAtLeast(0) } +
        progress.trackPositionMs.coerceIn(0, tracks[index].durationMs.coerceAtLeast(0)))
        .coerceIn(0, audiobookTotalDuration(tracks))
}

internal fun audiobookTarget(tracks: List<BookTrackRecord>, totalPositionMs: Long): BookPlaybackTarget {
    require(tracks.isNotEmpty()) { "An audiobook needs at least one track" }
    val total = audiobookTotalDuration(tracks)
    val bounded = totalPositionMs.coerceIn(0, total)
    var start = 0L
    var index = tracks.lastIndex
    for (candidate in tracks.indices) {
        val end = start + tracks[candidate].durationMs.coerceAtLeast(0)
        if (bounded < end || candidate == tracks.lastIndex) {
            index = candidate
            break
        }
        start = end
    }
    return BookPlaybackTarget(tracks[index].id, (bounded - start).coerceIn(0, tracks[index].durationMs.coerceAtLeast(0)))
}

internal fun audiobookStatus(tracks: List<BookTrackRecord>, progress: BookProgress?): AudiobookStatus {
    val position = audiobookTotalPosition(tracks, progress)
    val played = progress?.started == true
    return when {
        !played && position == 0L -> AudiobookStatus.NOT_STARTED
        played && audiobookTotalDuration(tracks).endsAt(position) -> AudiobookStatus.FINISHED
        else -> AudiobookStatus.IN_PROGRESS
    }
}

// The decoded MP3 can end before the duration reported by its metadata.
internal fun audiobookTrackPosition(last: BookTrackRecord?, trackId: String?, positionMs: Long, ended: Boolean): Long {
    if (ended && last != null && last.id == trackId) return last.durationMs.coerceAtLeast(0)
    return positionMs.coerceAtLeast(0)
}

private fun Long.endsAt(positionMs: Long): Boolean = this > 0 && positionMs >= this

internal fun AudiobookBook.hasReachedEnd(positionMs: Long): Boolean = durationMs.endsAt(positionMs)

internal fun audiobookOpeningTarget(book: AudiobookBook, saved: BookProgress?): BookPlaybackTarget {
    val position = audiobookTotalPosition(book.tracks, saved)
    return if (saved != null && position < book.durationMs) audiobookTarget(book.tracks, position)
    else BookPlaybackTarget(book.tracks.first().id, 0)
}

internal fun skipAudiobook(tracks: List<BookTrackRecord>, progress: BookProgress, deltaMs: Long): BookPlaybackTarget =
    audiobookTarget(tracks, audiobookTotalPosition(tracks, progress) + deltaMs)

internal fun navigateAudiobookChapter(tracks: List<BookTrackRecord>, currentTrackId: String, direction: Int): BookPlaybackTarget {
    require(direction in -1..1)
    val current = tracks.indexOfFirst { it.id == currentTrackId }
    require(current >= 0)
    val target = (current + direction).coerceIn(tracks.indices)
    return BookPlaybackTarget(tracks[target].id, 0)
}

val AUDIOBOOK_SPEEDS = listOf(.25f, .5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
internal fun isAudiobookSpeed(speed: Float): Boolean = AUDIOBOOK_SPEEDS.any { abs(it - speed) < 0.0001f }
internal fun nextAudiobookSpeed(speed: Float): Float = AUDIOBOOK_SPEEDS[(AUDIOBOOK_SPEEDS.indexOf(speed) + 1) % AUDIOBOOK_SPEEDS.size]
