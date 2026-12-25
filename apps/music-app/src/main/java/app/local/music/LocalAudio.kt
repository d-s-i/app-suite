package app.local.music

import java.io.DataInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale

private val extensions = setOf("mp3", "m4a", "flac", "ogg", "opus", "wav", "mp4", "ogv")
internal fun isTrack(name: String, directory: Boolean): Boolean =
    !directory && name.substringAfterLast('.', "").lowercase(Locale.ROOT) in extensions

internal fun displayTrackTitle(title: String): String =
    if (isTrack(title, directory = false)) title.substringBeforeLast('.').trimEnd().ifBlank { title } else title

/** Keep one Vorbis logical stream from an Ogg container. Copied pages retain their checksums. */
internal fun copyVorbisStream(input: InputStream, output: OutputStream) {
    val source = DataInputStream(input)
    var serial: List<Byte>? = null
    while (true) {
        val page = readOggPage(source) ?: throw IOException("Complete Vorbis stream not found")
        serial = serial ?: page.initialVorbisSerial()
        if (serial != page.serial) continue
        page.writeTo(output)
        if (page.endsStream) return
    }
}

private val oggSignature = "OggS".encodeToByteArray()
private val vorbisSignature = "\u0001vorbis".encodeToByteArray()

private class OggPage(private val header: ByteArray, private val laces: ByteArray, private val payload: ByteArray) {
    val serial = header.slice(14..17)
    private val flags = header[5].toInt()
    val endsStream = flags and 4 != 0

    fun initialVorbisSerial(): List<Byte>? = serial.takeIf { startsVorbis() }

    private fun startsVorbis(): Boolean = flags and 2 != 0 && payload.size >= vorbisSignature.size &&
        payload.copyOfRange(0, vorbisSignature.size).contentEquals(vorbisSignature)

    fun writeTo(output: OutputStream) {
        output.write(header)
        output.write(laces)
        output.write(payload)
    }
}

private fun readOggPage(source: DataInputStream): OggPage? {
    val first = source.read()
    if (first < 0) return null
    val header = ByteArray(27)
    header[0] = first.toByte()
    source.readFully(header, 1, header.size - 1)
    if (!header.copyOfRange(0, 4).contentEquals(oggSignature) || header[4] != 0.toByte()) {
        throw IOException("Invalid Ogg page")
    }
    val laces = ByteArray(header[26].toInt() and 255).also(source::readFully)
    val payload = ByteArray(laces.sumOf { it.toInt() and 255 }).also(source::readFully)
    return OggPage(header, laces, payload)
}
