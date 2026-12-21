package app.local.audiobook

import java.util.Locale
import kotlin.math.roundToLong

data class TrackCandidate(val name: String, val directory: Boolean)
internal fun isAudioTrack(name: String, directory: Boolean): Boolean =
    !directory && (name.endsWith(".mp3", true) || name.endsWith(".m4a", true))

fun folderTracks(items: List<TrackCandidate>): List<TrackCandidate> = items.filter {
    isAudioTrack(it.name, it.directory)
}.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

fun displayTitle(metadata: String?, fallback: String) = metadata?.takeIf(String::isNotBlank) ?: fallback
fun displayAuthor(metadata: String?) = metadata?.takeIf(String::isNotBlank) ?: "Auteur inconnu"
fun formatDuration(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}
fun seekBy(current: Long, delta: Long, duration: Long): Long = (current + delta).coerceIn(0, duration.coerceAtLeast(0))

internal fun skipAction(delta: Long): String = if (delta < 0) "backward" else "forward"

internal fun skippedSavedBook(books: List<AudioBook>, selected: AudioBook, delta: Long): AudioBook {
    val latest = books.firstOrNull { it.id == selected.id } ?: selected
    return latest.copy(position = seekBy(latest.position, delta, latest.duration))
}

internal fun acceptsPlaybackRequest(action: String, requestedBook: String?, activeBook: String?): Boolean = when (action) {
    "open" -> true
    "seek" -> activeBook != null && requestedBook == activeBook
    else -> activeBook != null
}

internal fun resumePosition(position: Long, duration: Long): Long =
    if (duration > 0 && position >= duration) 0L else position

internal fun chapterDestination(action: String, selected: Int, current: Int, last: Int): Int = when (action) {
    "chapter" -> selected.coerceIn(0, last)
    "next" -> (current + 1).coerceAtMost(last)
    else -> (current - 1).coerceAtLeast(0)
}
internal fun trackStartMs(book: AudioBook, trackIndex: Int): Long = book.tracks.take(trackIndex).sumOf { it.duration }

internal fun chapterSeekPosition(book: AudioBook, embedded: List<EmbeddedChapter>, action: String,
    selected: Int, trackIndex: Int, position: () -> Long): Long? = when {
    book.folder -> trackStartMs(book, chapterDestination(action, selected, trackIndex, book.tracks.lastIndex))
    embedded.isNotEmpty() -> embedded[chapterDestination(action, selected,
        embeddedChapterAt(embedded, position()), embedded.lastIndex)].startMs
    else -> null
}

internal fun progressFraction(position: Long, duration: Long): Float =
    if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f

internal fun timelineCanSeek(book: AudioBook): Boolean = !book.missing && book.duration > 0

internal fun savedProgressFraction(book: AudioBook): Float? =
    if (book.position > 0 && book.duration > 0) progressFraction(book.position, book.duration) else null

internal fun libraryCountLabel(count: Int): String =
    "$count ${if (count == 1) "livre" else "livres"} sur cet appareil"

fun timelineSeekPosition(x: Float, width: Float, duration: Long, thumbRadius: Float): Long {
    if (duration <= 0 || !x.isFinite() || !width.isFinite()) return 0
    val radius = thumbRadius.coerceAtLeast(0f)
    val trackWidth = width - 2 * radius
    if (trackWidth <= 0) return 0
    val fraction = ((x - radius) / trackWidth).coerceIn(0f, 1f)
    return (fraction.toDouble() * duration).roundToLong().coerceIn(0L, duration)
}
data class EmbeddedChapter(val title: String, val startMs: Long)
fun embeddedChapterAt(chapters: List<EmbeddedChapter>, position: Long): Int =
    chapters.indexOfLast { it.startMs <= position }.coerceAtLeast(0)
fun embeddedChapterTarget(chapters: List<EmbeddedChapter>, position: Long, direction: Int): Long {
    require(chapters.isNotEmpty() && direction in -1..1)
    return chapters[(embeddedChapterAt(chapters, position) + direction).coerceIn(chapters.indices)].startMs
}
fun chapterAt(durations: List<Long>, position: Long): Int {
    var start = 0L
    var current = 0
    durations.forEachIndexed { index, duration ->
        if (position >= start) current = index
        start += duration
    }
    return current
}
internal fun playCommand(active: Boolean, playing: Boolean): String = when {
    !active -> "open"
    playing -> "pause"
    else -> "resume"
}

internal data class PlayerProgress(val active: Boolean, val playing: Boolean, val elapsed: Long) {
    fun displayedPosition(preview: Long?) = preview ?: elapsed
}

internal fun playerProgress(book: AudioBook, activeBook: String?, playing: Boolean, elapsed: Long): PlayerProgress =
    if (activeBook == book.id) PlayerProgress(true, playing, elapsed)
    else PlayerProgress(false, false, book.position)

internal data class PlayerChapters(val names: List<String>, val current: Int) {
    val hasNavigation get() = names.size > 1
    fun visibleWhen(expanded: Boolean) = expanded && hasNavigation
}

internal fun playerChapters(book: AudioBook, activeIndex: Int?, position: Long,
    embedded: List<EmbeddedChapter>): PlayerChapters {
    if (!book.folder && activeIndex != null && embedded.isNotEmpty()) {
        return PlayerChapters(embedded.map { it.title }, embeddedChapterAt(embedded, position))
    }
    val names = if (book.folder) book.tracks.map { it.name } else emptyList()
    return PlayerChapters(names, activeIndex ?: chapterAt(book.tracks.map { it.duration }, position))
}

internal data class BookSeek(val position: Long, val trackIndex: Int, val trackOffset: Long, val atEnd: Boolean)

internal fun planBookSeek(book: AudioBook, requested: Long): BookSeek {
    val position = requested.coerceIn(0, book.duration.coerceAtLeast(0))
    val track = chapterAt(book.tracks.map { it.duration }, position)
    val trackStart = trackStartMs(book, track)
    return BookSeek(position, track, (position - trackStart).coerceAtLeast(0),
        book.duration > 0 && position == book.duration)
}

val SPEEDS = listOf(.25f, .5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
fun formatSpeed(speed: Float): String = if (speed == speed.toInt().toFloat()) "${speed.toInt()}×" else "$speed×"
