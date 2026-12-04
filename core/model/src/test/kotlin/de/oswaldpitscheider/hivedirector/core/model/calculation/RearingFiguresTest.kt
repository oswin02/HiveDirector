package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate

// RS-12, RS-13: rates and totals of rearing series.
class RearingFiguresTest {

    private val day = LocalDate.of(2027, 5, 20)

    private fun series(grafted: Int? = null, accepted: Int? = null, laying: Int? = null) =
        RearingSeries(testMeta(), "2027-1", day, grafted = grafted, accepted = accepted, laying = laying)

    @Test
    fun `RS-12 acceptance and success rate in percent, rounded to a whole number`() {
        val series = series(grafted = 8, accepted = 5, laying = 1)

        // 62.5 and 12.5
        assertEquals(63, RearingFigures.acceptanceRate(series))
        assertEquals(13, RearingFigures.successRate(series))
        assertEquals(33, RearingFigures.acceptanceRate(series(grafted = 3, accepted = 1)))
        assertEquals(0, RearingFigures.successRate(series(grafted = 3, laying = 0)))
    }

    @Test
    fun `RS-12 without both values or with 0 grafted there is no rate`() {
        assertNull(RearingFigures.acceptanceRate(series(grafted = 8)))
        assertNull(RearingFigures.acceptanceRate(series(accepted = 5)))
        assertNull(RearingFigures.successRate(series(grafted = 8, accepted = 5)))
        assertNull(RearingFigures.acceptanceRate(series(grafted = 0, accepted = 0)))
        assertNull(RearingFigures.successRate(series(grafted = 0, laying = 0)))
    }

    @Test
    fun `RS-13 the totals add the series that are not cancelled, a series counts in a rate only with both values`() {
        val totals = RearingFigures.totals(
            listOf(
                series(grafted = 20, accepted = 10, laying = 5),
                series(grafted = 30),
                series(accepted = 7, laying = 3),
                series(grafted = 10, accepted = 10, laying = 10).copy(cancelledDate = day),
            ),
        )

        assertEquals(RearingTotals(grafted = 50, accepted = 17, capped = null, hatched = null, laying = 8, acceptanceRate = 50, successRate = 25), totals)
    }

    @Test
    fun `RS-13 without any series with numbers the totals are empty`() {
        assertEquals(RearingTotals(), RearingFigures.totals(listOf(series(), series(grafted = 5).copy(cancelledDate = day))))
    }
}
