package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// BT-08: the yield of a colony and year and its quotient to the operation's average.
class RemovalYieldsTest {

    private val a = UUID.randomUUID()
    private val b = UUID.randomUUID()
    private val c = UUID.randomUUID()

    private fun removal(colony: UUID, date: String, kg: Int?, entered: Boolean = true, deleted: Boolean = false) = HarvestRemoval(
        testMeta().let { if (deleted) it.copy(deletedAt = java.time.Instant.EPOCH) else it }, colony, LocalDate.parse(date),
        amount = kg?.let { Grams(it * 1000) }, amountEntered = entered,
    )

    @Test
    fun `BT-08 the yield of a year is the sum of the removals of the colony, the quotient is against the average of the colonies with a removal`() {
        val list = listOf(
            removal(a, "2026-05-20", 20), removal(a, "2026-07-10", 10),
            removal(b, "2026-06-01", 15),
            removal(c, "2026-06-02", 5),
            removal(a, "2025-06-01", 8), removal(b, "2025-06-01", 8),
        )

        val yields = RemovalYields.ofColony(a, list)

        assertEquals(listOf(2026, 2025), yields.map { it.year })
        assertEquals(30_000, yields[0].grams)
        // The average of 30, 15 and 5 kg is 16.67 kg; 30 / 16.67 = 1.8.
        assertEquals(1.8, yields[0].quotient)
        assertEquals(1.0, yields[1].quotient)
    }

    @Test
    fun `BT-08 colonies without a removal in that year are not in the average, and a year without a removal is not listed`() {
        val list = listOf(removal(a, "2026-05-20", 12), removal(b, "2025-05-20", 30))

        val yields = RemovalYields.ofColony(a, list)

        assertEquals(listOf(2026), yields.map { it.year })
        assertEquals(1.0, yields.single().quotient)
        assertTrue(RemovalYields.ofColony(c, list).isEmpty())
    }

    @Test
    fun `BT-08 a removal without an amount counts nothing and a deleted one is ignored`() {
        val list = listOf(removal(a, "2026-05-20", 10), removal(a, "2026-06-20", null), removal(a, "2026-07-20", 99, deleted = true), removal(b, "2026-06-01", 10))

        val yield = RemovalYields.ofColony(a, list).single()

        assertEquals(10_000, yield.grams)
        assertEquals(1.0, yield.quotient)
    }

    @Test
    fun `BT-08 an estimate from combs makes the yield estimated`() {
        val list = listOf(removal(a, "2026-05-20", 10), removal(a, "2026-06-20", 6, entered = false), removal(b, "2026-06-01", 10))

        assertTrue(RemovalYields.ofColony(a, list).single().estimated)
        assertFalse(RemovalYields.ofColony(b, list).single().estimated)
    }

    @Test
    fun `BT-08 with no amount in the whole year there is no quotient`() {
        val list = listOf(removal(a, "2026-05-20", null))

        assertNull(RemovalYields.ofColony(a, list).single().quotient)
    }
}
