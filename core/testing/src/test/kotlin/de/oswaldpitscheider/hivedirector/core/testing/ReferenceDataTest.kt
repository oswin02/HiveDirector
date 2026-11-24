package de.oswaldpitscheider.hivedirector.core.testing

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** LO-01 to LO-03, EV-12: the reference data covers ten years of a large operation. */
class ReferenceDataTest {
    private val data = ReferenceData()

    @Test
    fun `the reference data covers ten years of inspections, treatments and placements`() {
        assertEquals(150_000, data.inspections.size)
        assertEquals(15_000, data.treatments.size)
        assertEquals(11_000, data.placements.size)
        assertEquals(TODAY.minusDays(10L + 149 * 24), data.inspections.minOf { it.date })
        assertEquals(10, data.harvestBatches.size)
    }

    @Test
    fun `every year brings harvest, hours, bookings and sales`() {
        assertEquals(10_000, data.harvestEntries.size)
        assertEquals(50_000, data.timeEntries.size)
        assertEquals(20_000, data.bookings.size)
        assertEquals(10_000, data.sales.size)
    }
}
