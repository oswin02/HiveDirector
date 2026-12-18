package de.oswaldpitscheider.hivedirector.core.model.sync

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SyncFileCompressionTest {

    @Test
    fun `LO-03 the file is compressed with gzip and read back unchanged`() {
        val text = """{"format":"hivedirector-sync","formatVersion":2,"apiaries":[{"name":"Obstwiese – Süd"}]}""" + "\n"

        val bytes = SyncFileCompression.compress(text)

        assertEquals(listOf(0x1f.toByte(), 0x8b.toByte()), bytes.take(2))
        assertEquals(text, SyncFileCompression.decompress(bytes))
    }

    @Test
    fun `LO-03 content that is not gzip is unreadable`() {
        assertNull(SyncFileCompression.decompress("{ plain json }".encodeToByteArray()))
    }

    @Test
    fun `SY-37 a file that unpacks to more than the limit is too large`() {
        val packed = SyncFileCompression.compress("x".repeat(2_000))

        assertNull(SyncFileCompression.unpack(packed, maxText = 1_000))
        assertEquals("x".repeat(2_000), SyncFileCompression.unpack(packed, maxText = 2_000))
    }

    @Test
    fun `SY-37 a file larger than the packed limit is too large, a smaller one that is not gzip goes on as text`() {
        assertNull(SyncFileCompression.unpack("y".repeat(2_000).encodeToByteArray(), maxPacked = 1_000))
        assertEquals("not gzip", SyncFileCompression.unpack("not gzip".encodeToByteArray(), maxPacked = 1_000))
    }

    @Test
    fun `SY-37 the limits are 32 MB packed and 128 MB unpacked`() {
        assertEquals(32 * 1024 * 1024, SyncFileCompression.MAX_PACKED_BYTES)
        assertEquals(128 * 1024 * 1024, SyncFileCompression.MAX_TEXT_BYTES)
    }
}
