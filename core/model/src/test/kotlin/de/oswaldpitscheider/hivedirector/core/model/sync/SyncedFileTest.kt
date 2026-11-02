package de.oswaldpitscheider.hivedirector.core.model.sync

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SyncedFileTest {

    @Test
    fun `ADR 0039 the same text gives the same fingerprint, any change another one`() {
        val text = """{"format":"hivedirector-sync","formatVersion":3}"""

        assertEquals(SyncedFile.fingerprint(text), SyncedFile.fingerprint(String(text.toCharArray())))
        assertNotEquals(SyncedFile.fingerprint(text), SyncedFile.fingerprint(text.replace("3", "4")))
        assertNotEquals(SyncedFile.fingerprint(text), SyncedFile.fingerprint("$text\n"))
    }

    @Test
    fun `ADR 0039 the fingerprint carries the format version, so an app update makes the next run a full one`() {
        assertTrue(SyncedFile.fingerprint("x").startsWith("${SyncFileCodec.FORMAT_VERSION}:"))
    }
}
