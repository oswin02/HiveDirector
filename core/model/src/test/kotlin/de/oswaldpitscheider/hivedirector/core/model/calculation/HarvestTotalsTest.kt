package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.TEST_DEVICE
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class HarvestTotalsTest {

    private val batch = HarvestBatch(testMeta(), code = "2026-01", date = LocalDate.parse("2026-07-01"))

    private fun entry(grams: Int, batchId: UUID = batch.meta.id, colonyId: UUID? = null) =
        HarvestEntry(testMeta(), batchId, colonyId, Grams(grams))

    @Test
    fun `HV-06 the batch total is the sum of its entries`() {
        val entries = listOf(entry(12_500), entry(8_250, colonyId = UUID.randomUUID()), entry(1_000, batchId = UUID.randomUUID()))

        assertEquals(Grams(20_750), HarvestTotals.batchTotal(batch, entries))
    }

    @Test
    fun `HV-06 a batch without entries totals zero`() {
        assertEquals(Grams(0), HarvestTotals.batchTotal(batch, emptyList()))
    }

    @Test
    fun `HV-06 deleted entries do not count`() {
        val deleted = entry(5_000).let { it.copy(meta = it.meta.delete(Instant.parse("2026-07-02T08:00:00Z"), TEST_DEVICE)) }

        assertEquals(Grams(1_000), HarvestTotals.batchTotal(batch, listOf(entry(1_000), deleted)))
    }

    @Test
    fun `HV-06 a total too large for grams fails instead of overflowing`() {
        assertThrows<ArithmeticException> { HarvestTotals.batchTotal(batch, listOf(entry(Int.MAX_VALUE), entry(1))) }
    }

    @Test
    fun `HV-06 the total is not stored on the batch`() {
        val fields = HarvestBatch::class.java.declaredFields.map { it.name.lowercase() }

        assertTrue(fields.none { "total" in it || "amount" in it }, "HarvestBatch fields: $fields")
    }
}
