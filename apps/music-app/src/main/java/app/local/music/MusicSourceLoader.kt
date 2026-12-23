package app.local.music

import android.content.ContentResolver
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext

/** Owns source preparation and the temporary file for one selected item. */
internal class MusicSourceLoader(private val resolver: ContentResolver, private val cacheDir: File) {
    suspend fun load(track: Track, player: Player, onReset: () -> Unit, onReady: () -> Unit,
        autoPlay: () -> Boolean, report: (String) -> Unit) {
        withContext(Dispatchers.Main.immediate) {
            player.stop()
            player.clearMediaItems()
        }
        onReset()
        val extracted = File(cacheDir, "music-${UUID.randomUUID()}.ogg")
        try {
            val source = withContext(Dispatchers.IO) { playbackUri(track, extracted) }
            withContext(Dispatchers.Main.immediate) {
                player.setMediaItem(MediaItem.fromUri(source))
                player.prepare()
                onReady()
                if (autoPlay()) player.play()
            }
            awaitCancellation()
        } catch (_: IOException) {
            report("Impossible de lire ce morceau.")
        } catch (_: SecurityException) {
            report("Accès au morceau refusé.")
        } finally {
            extracted.delete()
        }
    }

    private fun playbackUri(track: Track, file: File): Uri {
        if (!track.name.endsWith(".ogv", ignoreCase = true)) return track.uri
        val input = resolver.openInputStream(track.uri) ?: throw IOException("Unreadable track")
        input.buffered().use { source -> file.outputStream().buffered().use { copyVorbisStream(source, it) } }
        return Uri.fromFile(file)
    }
}
