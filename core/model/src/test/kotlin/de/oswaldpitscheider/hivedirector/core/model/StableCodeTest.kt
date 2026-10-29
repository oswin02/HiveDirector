package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// Codes are stored and synced. They are never renamed or removed (data model, "Value Conventions").
// If one of these lists has to change, only additions are allowed.
class StableCodeTest {

    @Test
    fun `hive status codes are stable`() {
        assertEquals(listOf("ACTIVE", "RETIRED"), HiveStatus.entries.map { it.code })
    }

    @Test
    fun `colony status codes are stable`() {
        assertEquals(
            listOf("ACTIVE", "DEAD", "MERGED", "SOLD", "ABSCONDED"),
            ColonyStatus.entries.map { it.code },
        )
    }

    @Test
    fun `colony origin codes are stable`() {
        assertEquals(
            listOf("SWARM", "SPLIT", "PURCHASED", "PACKAGE", "OTHER"),
            ColonyOrigin.entries.map { it.code },
        )
    }

    @Test
    fun `queen cells codes are stable`() {
        assertEquals(
            listOf("NONE", "PLAY_CUPS", "SWARM", "SUPERSEDURE", "EMERGENCY"),
            QueenCells.entries.map { it.code },
        )
    }

    @Test
    fun `fromCode finds every entry by its code`() {
        HiveStatus.entries.forEach { assertEquals(it, HiveStatus.fromCode(it.code)) }
        ColonyStatus.entries.forEach { assertEquals(it, ColonyStatus.fromCode(it.code)) }
        ColonyOrigin.entries.forEach { assertEquals(it, ColonyOrigin.fromCode(it.code)) }
        QueenCells.entries.forEach { assertEquals(it, QueenCells.fromCode(it.code)) }
    }

    @Test
    fun `fromCode returns null for an unknown code`() {
        assertNull(ColonyStatus.fromCode("HIBERNATING"))
        assertNull(ColonyStatus.fromCode("active"))
    }
}
