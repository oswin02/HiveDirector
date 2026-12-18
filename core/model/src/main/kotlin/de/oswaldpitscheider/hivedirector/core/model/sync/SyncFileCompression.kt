package de.oswaldpitscheider.hivedirector.core.model.sync

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** The sync file in the folder is gzip-compressed UTF-8 (LO-03, ADR 0032). */
object SyncFileCompression {
    fun compress(text: String): ByteArray =
        ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(text.encodeToByteArray()) } }.toByteArray()

    /**
     * The text of a file in the folder: unpacked, or as it is when it is not gzip, so the codec can report it as damaged
     * (SY-07). Null when it is too large (SY-37).
     */
    fun unpack(bytes: ByteArray, maxPacked: Int = MAX_PACKED_BYTES, maxText: Int = MAX_TEXT_BYTES): String? {
        if (bytes.size > maxPacked) return null
        if (!isGzip(bytes)) return bytes.decodeToString()
        return try {
            GZIPInputStream(ByteArrayInputStream(bytes)).use { input -> readAtMost(input, maxText) }?.decodeToString()
        } catch (_: IOException) {
            bytes.decodeToString()
        }
    }

    /** At most [limit] bytes of [input]; null when it holds more. */
    fun readAtMost(input: InputStream, limit: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) return out.toByteArray()
            total += read
            if (total > limit) return null
            out.write(buffer, 0, read)
        }
    }

    private fun isGzip(bytes: ByteArray) = bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()

    private const val BUFFER = 64 * 1024

    /** SY-37: the largest file read from the folder, packed. */
    const val MAX_PACKED_BYTES = 32 * 1024 * 1024

    /** SY-37: the largest text a file may unpack to. */
    const val MAX_TEXT_BYTES = 128 * 1024 * 1024

    /** The text, or null when [bytes] are not gzip, e.g. a file someone saved unpacked. */
    fun decompress(bytes: ByteArray): String? = try {
        GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() }.decodeToString()
    } catch (_: IOException) {
        null
    }
}
