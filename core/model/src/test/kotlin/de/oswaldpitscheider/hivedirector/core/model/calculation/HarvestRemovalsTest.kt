package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class HarvestRemovalsTest {

    private val colony = UUID.randomUUID()
    private val day = LocalDate.of(2026, 7, 10)
    private val batch = HarvestBatch(testMeta(), "2026-07-A", day)
    private val live = HarvestExtraction(testMeta(), batch.meta.id, day, null, Grams(30_000))
    private val gone = HarvestExtraction(testMeta().let { it.copy(deletedAt = it.updatedAt) }, batch.meta.id, day, null, Grams(5_000))

    private fun removal(extractionId: UUID? = null, grams: Int = 10_000) =
        HarvestRemoval(testMeta(), colony, day, 5, Grams(grams), extractionId = extractionId)

    @Test
    fun `HV-21 a removal is open when it is in no extraction, or in one that was deleted`() {
        val free = removal()
        val taken = removal(live.meta.id)
        val freed = removal(gone.meta.id)

        assertEquals(listOf(free, freed), HarvestRemovals.open(listOf(free, taken, freed), listOf(live, gone)))
    }

    @Test
    fun `HV-22 the removals of an extraction are the ones that point at a live extraction`() {
        val taken = removal(live.meta.id)
        val freed = removal(gone.meta.id)

        assertEquals(listOf(taken), HarvestRemovals.of(live.meta.id, listOf(taken, freed, removal())))
    }

    @Test
    fun `HV-22 the estimated sum counts the amounts of the removals, none while no amount is known`() {
        assertEquals(Grams(25_000), HarvestRemovals.estimatedSum(listOf(removal(grams = 10_000), removal(grams = 15_000))))
        assertEquals(Grams(10_000), HarvestRemovals.estimatedSum(listOf(removal(grams = 10_000), removal().copy(amount = null))))
        assertEquals(Grams(0), HarvestRemovals.estimatedSum(emptyList()))
    }

    @Test
    fun `HV-06 the batch total adds the extractions and the entries, not those of another batch or deleted ones`() {
        val entry = HarvestEntry(testMeta(), batch.meta.id, null, Grams(2_000))
        val other = HarvestExtraction(testMeta(), UUID.randomUUID(), day, null, Grams(9_000))

        assertEquals(Grams(32_000), HarvestTotals.batchTotal(batch, listOf(entry), listOf(live, gone, other)))
        assertEquals(Grams(2_000), HarvestTotals.batchTotal(batch, listOf(entry)))
    }
}
