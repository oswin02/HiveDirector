package de.oswaldpitscheider.hivedirector.core.model.sync

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ConflictCopiesTest {

    @Test
    fun `SY-26 names the cloud app adds to a sync file name are conflict copies`() {
        assertTrue(ConflictCopies.matches("hivedirector-bees (1).json.gz"))
        assertTrue(ConflictCopies.matches("hivedirector-bees (conflicted copy 2026-06-01).json.gz"))
        assertTrue(ConflictCopies.matches("hivedirector-bees-2019 (1).json.gz"))
        assertTrue(ConflictCopies.matches("hivedirector-bees_conflict.json.gz"))
    }

    @Test
    fun `SY-26 the main file, the year files and other files are not`() {
        assertFalse(ConflictCopies.matches("hivedirector-bees.json.gz"))
        assertFalse(ConflictCopies.matches("hivedirector-bees-2019.json.gz"))
        assertFalse(ConflictCopies.matches("hivedirector-bees (1).json"))
        assertFalse(ConflictCopies.matches("hivedirector-business (1).json.gz"))
        assertFalse(ConflictCopies.matches("hivedirector-person-1 (1).json.gz"))
        assertFalse(ConflictCopies.matches("notes (1).json.gz"))
    }

    @Test
    fun `SY-27 only copies whose stamp is the remembered one count as merged`() {
        val listed = listOf(ConflictCopy("a (1).json.gz", "1"), ConflictCopy("a (2).json.gz", "2"), ConflictCopy("a (3).json.gz", "3"))
        val remembered = SyncedFile("f", java.time.Instant.EPOCH, copyStamps = mapOf("a (1).json.gz" to "1", "a (2).json.gz" to "other"))

        assertEquals(listOf(listed[0]), ConflictCopies.merged(listed, remembered))
        assertEquals(emptyList<ConflictCopy>(), ConflictCopies.merged(listed, null))
    }
}
