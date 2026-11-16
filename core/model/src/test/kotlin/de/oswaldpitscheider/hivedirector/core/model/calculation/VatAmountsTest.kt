package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// MO-04: net = gross / (1 + rate), rounded to the cent; VAT = gross - net.
class VatAmountsTest {

    @Test
    fun `MO-04 net and VAT of a gross amount at 10 percent`() {
        val parts = VatAmounts.of(grossCents = 11_000, vatPermille = 100)

        assertEquals(VatAmounts(netCents = 10_000, vatCents = 1_000), parts)
    }

    @Test
    fun `MO-04 the net is rounded to the cent and the VAT is what is left, so both add up to the gross`() {
        val parts = VatAmounts.of(grossCents = 1_000, vatPermille = 220)

        assertEquals(820, parts.netCents)
        assertEquals(180, parts.vatCents)
        assertEquals(1_000, parts.netCents + parts.vatCents)
        val odd = VatAmounts.of(grossCents = 999, vatPermille = 220)
        assertEquals(819, odd.netCents)
        assertEquals(999, odd.netCents + odd.vatCents)
    }

    @Test
    fun `MO-04 a rate of zero leaves the net equal to the gross, and tenths of a percent count`() {
        assertEquals(VatAmounts(5_000, 0), VatAmounts.of(5_000, 0))
        assertEquals(VatAmounts(9_569, 431), VatAmounts.of(10_000, 45))
    }
}
