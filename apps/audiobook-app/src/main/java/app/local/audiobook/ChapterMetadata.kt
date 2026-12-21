package app.local.audiobook

import androidx.annotation.OptIn as AndroidXOptIn
import androidx.media3.common.Metadata
import androidx.media3.extractor.metadata.Chapter

/** Media3 exposes ID3 CHAP and MP4/QuickTime chapters as the same metadata interface. */
@AndroidXOptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
internal fun embeddedChapters(metadata: Metadata): List<EmbeddedChapter> =
    (0 until metadata.length()).mapNotNull { index ->
        val entry = metadata[index] as? Chapter ?: return@mapNotNull null
        if (entry.isHidden || entry.startTimeMs < 0) return@mapNotNull null
        val title = entry.title?.value?.takeIf(String::isNotBlank) ?: return@mapNotNull null
        EmbeddedChapter(title, entry.startTimeMs)
    }.distinctBy { it.startMs }.sortedBy { it.startMs }
