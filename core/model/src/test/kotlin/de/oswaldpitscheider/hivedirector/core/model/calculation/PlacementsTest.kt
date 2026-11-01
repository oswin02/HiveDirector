package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.TEST_DEVICE
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class PlacementsTest {

    private val colony = UUID.fromString("00000000-0000-0000-0000-0000000000c1")
    private val otherColony = UUID.fromString("00000000-0000-0000-0000-0000000000c2")
    private val hiveA = UUID.fromString("00000000-0000-0000-0000-0000000000a1")
    private val hiveB = UUID.fromString("00000000-0000-0000-0000-0000000000b1")

    private fun placement(colonyId: UUID, hiveId: UUID, from: String, to: String? = null) =
        ColonyPlacement(testMeta(), colonyId, hiveId, LocalDate.parse(from), to?.let(LocalDate::parse))

    // Moved from A to B on 1 June.
    private val moved = listOf(
        placement(colony, hiveA, "2026-04-10", "2026-06-01"),
        placement(colony, hiveB, "2026-06-01"),
    )

    @Test
    fun `the current hive of a colony is the hive of its open placement`() {
        assertEquals(hiveB, Placements.currentHive(colony, moved))
        assertNull(Placements.currentHive(otherColony, moved))
    }

    @Test
    fun `a colony with only closed placements has no current hive`() {
        assertNull(Placements.currentHive(colony, listOf(placement(colony, hiveA, "2026-04-10", "2026-06-01"))))
    }

    @Test
    fun `the current colony of a hive is the colony of its open placement, otherwise the hive is empty`() {
        assertEquals(colony, Placements.currentColony(hiveB, moved))
        assertNull(Placements.currentColony(hiveA, moved))
    }

    @Test
    fun `IN-06 the hive on a date is the hive of the placement covering that date`() {
        assertNull(Placements.hiveOn(colony, LocalDate.parse("2026-04-09"), moved))
        assertEquals(hiveA, Placements.hiveOn(colony, LocalDate.parse("2026-04-10"), moved))
        assertEquals(hiveA, Placements.hiveOn(colony, LocalDate.parse("2026-05-31"), moved))
        assertEquals(hiveB, Placements.hiveOn(colony, LocalDate.parse("2027-01-01"), moved))
    }

    @Test
    fun `IN-06 on a move day the new placement applies`() {
        assertEquals(hiveB, Placements.hiveOn(colony, LocalDate.parse("2026-06-01"), moved))
    }

    @Test
    fun `IN-06 on the day a placement is closed without a move the old hive still applies`() {
        val closed = listOf(placement(colony, hiveA, "2026-04-10", "2026-09-15"))

        assertEquals(hiveA, Placements.hiveOn(colony, LocalDate.parse("2026-09-15"), closed))
        assertNull(Placements.hiveOn(colony, LocalDate.parse("2026-09-16"), closed))
    }

    @Test
    fun `SY-19 when placements overlap after a sync, the one with the latest start applies`() {
        val overlapping = listOf(placement(colony, hiveA, "2026-04-10", "2026-07-01"), placement(colony, hiveB, "2026-06-01"))

        assertEquals(hiveA, Placements.hiveOn(colony, LocalDate.parse("2026-05-31"), overlapping))
        assertEquals(hiveB, Placements.hiveOn(colony, LocalDate.parse("2026-06-15"), overlapping))
    }

    @Test
    fun `deleted placements are ignored`() {
        val deleted = placement(colony, hiveB, "2026-06-01").let {
            it.copy(meta = it.meta.delete(Instant.parse("2026-06-02T08:00:00Z"), TEST_DEVICE))
        }

        assertNull(Placements.currentHive(colony, listOf(deleted)))
        assertNull(Placements.currentColony(hiveB, listOf(deleted)))
        assertNull(Placements.hiveOn(colony, LocalDate.parse("2026-06-01"), listOf(deleted)))
    }
}
