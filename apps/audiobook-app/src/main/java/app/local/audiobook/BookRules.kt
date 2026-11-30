package app.local.audiobook

import java.util.Locale

data class TrackCandidate(val name: String, val directory: Boolean)
fun folderTracks(items: List<TrackCandidate>): List<TrackCandidate> = items.filter {
    !it.directory && (it.name.endsWith(".mp3", true) || it.name.endsWith(".m4a", true))
}.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

fun displayTitle(metadata: String?, fallback: String) = metadata?.takeIf(String::isNotBlank) ?: fallback
fun displayAuthor(metadata: String?) = metadata?.takeIf(String::isNotBlank) ?: "Auteur inconnu"
fun formatDuration(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}
fun seekBy(current: Long, delta: Long, duration: Long): Long = (current + delta).coerceIn(0, duration.coerceAtLeast(0))
fun chapterAt(durations: List<Long>, position: Long): Int {
    var start = 0L
    var current = 0
    durations.forEachIndexed { index, duration ->
        if (position >= start) current = index
        start += duration
    }
    return current
}
val SPEEDS = listOf(.25f, .5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
