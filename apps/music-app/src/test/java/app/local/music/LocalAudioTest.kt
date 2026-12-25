package app.local.music

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class LocalAudioTest {
    @Test fun onlySupportedFilesFromImmediateChildrenAreListed() {
        val entries = listOf("a.mp3", "Album", "b.OGV", "c.txt", "d.opus", "folder.wav")
        assertEquals(listOf("a.mp3", "b.OGV", "d.opus"), entries.filter { isTrack(it, it in listOf("Album", "folder.wav")) })
    }

    @Test fun displayTitlesOmitOnlyTheFinalSupportedFileExtension() {
        assertEquals("Nom. Live", displayTrackTitle("Nom. Live.FLAC"))
        assertEquals("Nom", displayTrackTitle("Nom.mp3"))
        assertEquals("Nom. Live", displayTrackTitle("Nom. Live"))
        assertEquals(".ogg", displayTrackTitle(".ogg"))
    }

    @Test fun extractsOnlyVorbisPagesWithoutChangingThem() {
        val video = page(1, 2, "theora")
        val audio = page(2, 2, "\u0001vorbis")
        val end = page(2, 4, "audio payload")
        val output = ByteArrayOutputStream()
        copyVorbisStream(ByteArrayInputStream(video + audio + page(1, 4, "video payload") + end), output)
        assertArrayEquals(audio + end, output.toByteArray())
    }

    @Test fun extractsVorbisFromTheRealTheoraVorbisFixture() {
        val input = checkNotNull(javaClass.getResourceAsStream("/Clip-Ogg.ogv")).use { it.readBytes() }
        val output = ByteArrayOutputStream()
        assertEquals("theora", input.copyOfRange(29, 35).decodeToString())
        copyVorbisStream(ByteArrayInputStream(input), output)
        val bytes = output.toByteArray()
        assertEquals("vorbis", bytes.copyOfRange(29, 35).decodeToString())
        assertTrue(bytes.size < input.size)
    }

    @Test fun rejectsMissingAudioAndTruncatedPages() {
        for (bytes in listOf(page(1, 6, "theora"), page(2, 6, "\u0001vorbis").dropLast(1).toByteArray())) {
            assertThrows(IOException::class.java) {
                copyVorbisStream(ByteArrayInputStream(bytes), ByteArrayOutputStream())
            }
        }
    }

    private fun page(serial: Int, flags: Int, payload: String): ByteArray = ByteArray(28).apply {
        "OggS".encodeToByteArray().copyInto(this)
        this[5] = flags.toByte()
        this[14] = serial.toByte()
        this[26] = 1
        this[27] = payload.length.toByte()
    } + payload.encodeToByteArray()
}
