package de.oswaldpitscheider.hivedirector.core.model.sync

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** The sync file in the folder is gzip-compressed UTF-8 (LO-03, ADR 0032). */
object SyncFileCompression {
    fun compress(text: String): ByteArray =
        ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(text.encodeToByteArray()) } }.toByteArray()

    /** The text, or null when [bytes] are not gzip, e.g. a file someone saved unpacked. */
    fun decompress(bytes: ByteArray): String? = try {
        GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() }.decodeToString()
    } catch (_: IOException) {
        null
    }
}
