package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

// SA-03: the total of a sale is calculated from its lines, never stored.
class SaleTotalsTest {

    private val sale = UUID(0, 1)
    private fun jars(count: Int, priceCents: Int, vat: Int? = null) = SaleLine(testMeta(), sale, UUID(0, 2), UUID(0, 3), 500, count, null, priceCents, vat)
    private fun loose(grams: Int, perKiloCents: Int) = SaleLine(testMeta(), sale, UUID(0, 2), UUID(0, 3), null, null, grams, perKiloCents)

    @Test
    fun `SA-03 jars are counted at their price`() {
        assertEquals(15_600, SaleTotals.lineCents(jars(24, 650)))
    }

    @Test
    fun `SA-03 loose honey is counted per kilogram and rounded half up to the cent`() {
        assertEquals(4_000, SaleTotals.lineCents(loose(2_500, 1_600)))
        assertEquals(1_667, SaleTotals.lineCents(loose(1_042, 1_600)))
        assertEquals(1, SaleTotals.lineCents(loose(1, 500)))
        assertEquals(0, SaleTotals.lineCents(loose(1, 499)))
    }

    @Test
    fun `SA-03 the total is the sum of the live lines, and zero without lines`() {
        assertEquals(15_600L + 4_000L, SaleTotals.totalCents(listOf(jars(24, 650), loose(2_500, 1_600))))
        assertEquals(0L, SaleTotals.totalCents(emptyList()))
        val gone = jars(10, 100).let { it.copy(meta = it.meta.delete(java.time.Instant.parse("2026-11-16T10:00:00Z"), it.meta.updatedBy)) }
        assertEquals(15_600L, SaleTotals.totalCents(listOf(jars(24, 650), gone)))
    }

    @Test
    fun `SA-03 the VAT of a line is split from its total at its rate, none without a rate`() {
        assertEquals(VatAmounts(14_182, 1_418), SaleTotals.lineVat(jars(24, 650, vat = 100)))
        assertEquals(null, SaleTotals.lineVat(jars(24, 650)))
    }
}
