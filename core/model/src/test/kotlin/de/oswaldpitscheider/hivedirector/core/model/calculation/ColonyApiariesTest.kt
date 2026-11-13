package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// LO-09, LO-11: where each colony stands now.
class ColonyApiariesTest {

    private val linde = UUID.randomUUID()
    private val akazie = UUID.randomUUID()
    private val onLinde = Hive(testMeta(), HiveNumber("V-1"), apiaryId = linde)
    private val nowhere = Hive(testMeta(), HiveNumber("V-2"))
    private fun placement(colony: UUID, hive: Hive, to: LocalDate? = null) = ColonyPlacement(testMeta(), colony, hive.meta.id, LocalDate.of(2026, 5, 1), to)

    @Test
    fun `LO-09 a colony stands at the apiary of the hive of its open placement`() {
        assertEquals(mapOf(akazie to linde), ColonyApiaries.of(listOf(placement(akazie, onLinde)), listOf(onLinde, nowhere)))
    }

    @Test
    fun `LO-11 colonies in a hive without an apiary, in an unknown hive or without an open placement are left out`() {
        val other = UUID.randomUUID()
        val placements = listOf(
            placement(akazie, nowhere),
            placement(other, onLinde, to = LocalDate.of(2026, 6, 1)),
            placement(UUID.randomUUID(), Hive(testMeta(), HiveNumber("V-3"), apiaryId = linde)),
        )

        assertEquals(emptyMap<UUID, UUID>(), ColonyApiaries.of(placements, listOf(onLinde, nowhere)))
    }

    @Test
    fun `LO-09 a deleted placement does not count`() {
        val deleted = placement(akazie, onLinde).let { it.copy(meta = it.meta.copy(deletedAt = Instant.parse("2026-06-01T00:00:00Z"))) }

        assertEquals(emptyMap<UUID, UUID>(), ColonyApiaries.of(listOf(deleted), listOf(onLinde)))
    }
}
