package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.testing.FakeHoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.batchStock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

// SA-09: the stock page.
class HoneyStockViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val honey = FakeHoneyStockRepository()

    private fun batch(code: String, date: String, type: String?, emptied: Boolean = false): HarvestBatch =
        batch(code, date).copy(honeyType = type, emptiedOn = if (emptied) LocalDate.parse("2026-09-01") else null)

    @Test
    fun `SA-09 the page lists the batches that are not emptied or still have stock, newest first`() {
        val open = batchStock(batch("A", "2026-07-01", "Blüte"), looseGrams = 1_000)
        val emptiedWithStock = batchStock(batch("B", "2026-08-01", "Wald", emptied = true), jars = mapOf(500 to 3))
        val emptiedAndGone = batchStock(batch("C", "2026-08-05", "Wald", emptied = true))
        honey.stocks.value = listOf(open, emptiedWithStock, emptiedAndGone)

        val state = HoneyStockViewModel(honey, TEST_CLOCK).state.value

        assertEquals(listOf("B", "A"), state.rows.map { it.batch.code })
        assertFalse(state.loading)
    }

    @Test
    fun `SA-09 the totals are per honey type and jar size, loose honey per type`() {
        honey.stocks.value = listOf(
            batchStock(batch("A", "2026-07-01", "Blüte"), looseGrams = 2_000, jars = mapOf(500 to 10)),
            batchStock(batch("B", "2026-08-01", "Blüte"), jars = mapOf(500 to 4, 250 to 6)),
            batchStock(batch("C", "2026-08-05", "Wald"), looseGrams = 500),
        )

        val totals = HoneyStockViewModel(honey, TEST_CLOCK).state.value.totals

        assertEquals(mapOf<String?, Long>("Blüte" to 2_000L, "Wald" to 500L), totals.looseGramsByType)
        assertEquals(mapOf<String?, Map<Int, Int>>("Blüte" to mapOf(500 to 14, 250 to 6)), totals.jarsByType)
    }

    @Test
    fun `SA-09 jars of unknown size are counted for the batch`() {
        honey.stocks.value = listOf(batchStock(batch("A", "2026-07-01", null), unknownSizeJars = 12))

        assertEquals(12, HoneyStockViewModel(honey, TEST_CLOCK).state.value.rows.single().unknownSizeJars)
    }

    @Test
    fun `SA-09 an open batch without stock is listed for 90 days after its last change, then it disappears`() {
        val now = TEST_CLOCK.now()
        honey.stocks.value = listOf(
            batchStock(batch("A", "2026-07-01", "Blüte"), lastChange = now.minus(java.time.Duration.ofDays(30))),
            batchStock(batch("B", "2026-07-02", "Blüte"), lastChange = now.minus(java.time.Duration.ofDays(120))),
        )

        assertEquals(listOf("A"), HoneyStockViewModel(honey, TEST_CLOCK).state.value.rows.map { it.batch.code })
    }
}
