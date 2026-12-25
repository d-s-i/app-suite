package app.local.music

import java.util.Locale

internal data class MusicDocument(val id: String, val name: String, val size: Long?, val modified: Long?) {
    fun canReuse(previous: MusicDocument): Boolean =
        size != null && size >= 0 && modified != null && modified > 0 && this == previous
}

internal data class TrackTags(val title: String, val artist: String?, val durationMs: Long)
internal data class IndexedTrack(val document: MusicDocument, val tags: TrackTags?, val addedAt: Long? = null)

internal fun reconcileMusicIndex(documents: List<MusicDocument>, previous: List<IndexedTrack>,
    detectedAt: Long, readTags: (MusicDocument) -> TrackTags?): List<IndexedTrack> {
    val byId = previous.associateBy { it.document.id }
    return documents.sortedWith(compareBy({ it.name.lowercase(Locale.ROOT) }, { it.id })).map { document ->
        val old = byId[document.id]
        val cached = old?.takeIf { document.canReuse(it.document) }?.tags
        IndexedTrack(document, cached ?: readTags(document), if (old == null) detectedAt else old.addedAt)
    }
}
