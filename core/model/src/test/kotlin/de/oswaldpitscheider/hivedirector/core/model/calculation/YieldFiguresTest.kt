package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// EV-02: the yield of a year per colony and apiary.
class YieldFiguresTest {

    private val hiveA = UUID(1, 1)
    private val hiveB = UUID(1, 2)
    private val apiaryA = UUID(2, 1)
    private val apiaryB = UUID(2, 2)
    private val c1 = UUID(3, 1)
    private val c2 = UUID(3, 2)
    private val c3 = UUID(3, 3)

    private val placements = listOf(
        ColonyPlacement(testMeta(), c1, hiveA, LocalDate.of(2025, 1, 1)),
        ColonyPlacement(testMeta(), c2, hiveA, LocalDate.of(2025, 1, 1)),
        ColonyPlacement(testMeta(), c3, hiveB, LocalDate.of(2025, 1, 1)),
    )
    private val stays = listOf(
        HiveStay(testMeta(), hiveA, apiaryA, LocalDate.of(2025, 1, 1)),
        HiveStay(testMeta(), hiveB, apiaryB, LocalDate.of(2025, 1, 1)),
    )

    private fun batch(date: String) = HarvestBatch(testMeta(), "B$date", LocalDate.parse(date))
    private fun entry(batch: HarvestBatch, colony: UUID?, grams: Int) = HarvestEntry(testMeta(), batch.meta.id, colony, Grams(grams))

    private val june26 = batch("2026-06-10")
    private val july25 = batch("2025-07-10")

    @Test
    fun `EV-02 the entries of batches dated in the year count per colony and per apiary`() {
        val entries = listOf(entry(june26, c1, 10_000), entry(june26, c2, 6_000), entry(june26, c3, 4_000), entry(july25, c1, 99_000))

        val yield = YieldFigures.of(2026, listOf(june26, july25), entries, placements, stays)

        assertEquals(20_000L, yield.totalGrams)
        assertEquals(listOf(c1, c2, c3), yield.perColony.map { it.colonyId })
        assertEquals(listOf(apiaryA to 16_000L, apiaryB to 4_000L), yield.perApiary.map { it.apiaryId to it.grams })
        assertEquals(listOf(2, 1), yield.perApiary.map { it.colonies })
        assertEquals(listOf(8_000L, 4_000L), yield.perApiary.map { it.averageGrams })
    }

    @Test
    fun `EV-02 the average is per colony with at least one entry, and a colony with several entries counts once`() {
        val entries = listOf(entry(june26, c1, 9_000), entry(june26, c1, 3_000), entry(june26, c2, 6_000))

        val yield = YieldFigures.of(2026, listOf(june26), entries, placements, stays)

        assertEquals(2, yield.perColony.size)
        assertEquals(9_000L, yield.averagePerColonyGrams)
    }

    @Test
    fun `EV-02 entries without a colony count in the total only`() {
        val yield = YieldFigures.of(2026, listOf(june26), listOf(entry(june26, null, 5_000), entry(june26, c1, 1_000)), placements, stays)

        assertEquals(6_000L, yield.totalGrams)
        assertEquals(listOf(c1), yield.perColony.map { it.colonyId })
        assertEquals(1_000L, yield.averagePerColonyGrams)
    }

    @Test
    fun `EV-02 a colony without a hive on the batch date belongs to no apiary, and without entries there is no average`() {
        val homeless = UUID(3, 9)
        val yield = YieldFigures.of(2026, listOf(june26), listOf(entry(june26, homeless, 2_000)), placements, stays)

        assertNull(yield.perApiary.single().apiaryId)
        assertNull(YieldFigures.of(2026, emptyList(), emptyList(), placements, stays).averagePerColonyGrams)
    }

    @Test
    fun `EV-02 deleted entries and batches are not counted, and the totals per year cover the last years`() {
        val gone = entry(june26, c1, 7_000).let { it.copy(meta = it.meta.delete(java.time.Instant.parse("2026-07-01T00:00:00Z"), it.meta.updatedBy)) }
        val entries = listOf(gone, entry(june26, c1, 1_000), entry(july25, c2, 3_000))

        assertEquals(1_000L, YieldFigures.of(2026, listOf(june26), entries, placements, stays).totalGrams)
        assertEquals(mapOf(2024 to 0L, 2025 to 3_000L, 2026 to 1_000L), YieldFigures.totalsByYear(2024..2026, listOf(june26, july25), entries))
    }
}
