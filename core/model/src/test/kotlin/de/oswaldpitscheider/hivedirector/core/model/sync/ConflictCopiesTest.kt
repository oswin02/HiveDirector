package de.oswaldpitscheider.hivedirector.core.model.sync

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
}
