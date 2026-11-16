package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// ST-04, ST-08, ST-09, ST-11: the stock of an item is calculated from its bookings and the fillings that name it.
class StockLevelsTest {

    private val jars = StockItem(testMeta(), "Glas 500 g", StockKind.JARS, StockUnit.PIECE, minimumMilli = 50_000)
    private val lids = StockItem(testMeta(), "Deckel", StockKind.LIDS, StockUnit.PIECE)
    private val batch = UUID(0, 1)

    private fun booking(item: StockItem, quantityMilli: Int, date: String = "2026-07-01", reason: StockReason = StockReason.PURCHASE) =
        StockBooking(testMeta(), item.meta.id, LocalDate.parse(date), quantityMilli, reason)

    private fun filling(jars: Int, date: String = "2026-07-20", jar: StockItem? = null, lid: StockItem? = null, label: StockItem? = null) = HarvestFilling(
        testMeta(), batch, LocalDate.parse(date), jars, jarItemId = jar?.meta?.id, lidItemId = lid?.meta?.id, labelItemId = label?.meta?.id,
    )

    @Test
    fun `ST-04 the stock is the sum of the bookings minus the jars of the fillings that name the item`() {
        val bookings = listOf(booking(jars, 240_000), booking(jars, -4_000, reason = StockReason.USE), booking(lids, 100_000))
        val fillings = listOf(filling(40, jar = jars, lid = lids), filling(24, jar = jars))

        assertEquals(240_000 - 4_000 - 64_000, StockLevels.levelOf(jars, bookings, fillings))
        assertEquals(100_000 - 40_000, StockLevels.levelOf(lids, bookings, fillings))
    }

    @Test
    fun `ST-04 an item without bookings and fillings has no stock, and a filling counts for every slot that names the item`() {
        assertEquals(0, StockLevels.levelOf(jars, emptyList(), emptyList()))
        assertEquals(-20_000, StockLevels.levelOf(jars, emptyList(), listOf(filling(10, jar = jars, lid = jars))))
    }

    @Test
    fun `ST-04 deleted bookings and fillings are not counted`() {
        val gone = booking(jars, 999_000).let { it.copy(meta = it.meta.delete(Instant.parse("2026-07-02T08:00:00Z"), it.meta.updatedBy)) }
        val goneFilling = filling(10, jar = jars).let { it.copy(meta = it.meta.delete(Instant.parse("2026-07-02T08:00:00Z"), it.meta.updatedBy)) }

        assertEquals(5_000, StockLevels.levelOf(jars, listOf(booking(jars, 5_000), gone), listOf(goneFilling)))
    }

    @Test
    fun `ST-08 the stock may become negative`() {
        assertEquals(-10_000, StockLevels.levelOf(jars, emptyList(), listOf(filling(10, jar = jars))))
        assertTrue(StockLevels.isNegative(-1))
        assertFalse(StockLevels.isNegative(0))
    }

    @Test
    fun `ST-09 an item is at or below its minimum when it has one and the stock does not exceed it`() {
        assertTrue(StockLevels.isLow(jars, 50_000))
        assertTrue(StockLevels.isLow(jars, 49_999))
        assertFalse(StockLevels.isLow(jars, 50_001))
        assertFalse(StockLevels.isLow(lids, -5))
    }

    @Test
    fun `ST-09 an inactive item is not counted as low`() {
        assertFalse(StockLevels.isLow(jars.copy(active = false), 0))
    }

    @Test
    fun `ST-11 the history lists bookings and fillings newest first, a filling with the quantity it took out`() {
        val first = booking(jars, 240_000, date = "2026-07-01")
        val second = booking(jars, -2_000, date = "2026-07-25", reason = StockReason.USE)
        val fill = filling(40, date = "2026-07-20", jar = jars, label = jars)

        val history = StockLevels.history(jars, listOf(first, second), listOf(fill))

        assertEquals(listOf(StockEntry.Manual(second), StockEntry.Filling(fill, -80_000), StockEntry.Manual(first)), history)
    }

    @Test
    fun `ST-11 the history of an item leaves out the bookings and fillings of other items`() {
        val history = StockLevels.history(jars, listOf(booking(lids, 5_000)), listOf(filling(10, lid = lids)))

        assertEquals(emptyList<StockEntry>(), history)
    }
}
