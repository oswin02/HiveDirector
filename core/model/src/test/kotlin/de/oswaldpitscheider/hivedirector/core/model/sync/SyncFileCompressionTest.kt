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
}
