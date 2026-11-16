package de.oswaldpitscheider.hivedirector.feature.stock

import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.repository.FillingStockItems
import de.oswaldpitscheider.hivedirector.core.testing.FakeStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.stockItem
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

// ST-06: the jar, lid and label item of a filling.
class FillingItemChoiceViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val stock = FakeStockRepository()
    private val viewModel by lazy { FillingItemChoiceViewModel(stock) }
    private val state get() = viewModel.state.value

    private val small = stockItem("Glas 250 g", StockKind.JARS)
    private val big = stockItem("Glas 500 g", StockKind.JARS)
    private val lid = stockItem("Deckel gold", StockKind.LIDS)
    private val label = stockItem("Etikett Blüte", StockKind.LABELS)
    private val feed = stockItem("Futter", StockKind.FEED, StockUnit.KG)

    @Test
    fun `ST-06 each slot offers the active items of its kind by name`() {
        stock.items.value = listOf(big, feed, small, lid, label, stockItem("Altes Glas", StockKind.JARS, active = false))

        assertEquals(listOf("Glas 250 g", "Glas 500 g"), state.jars.map { it.name })
        assertEquals(listOf("Deckel gold"), state.lids.map { it.name })
        assertEquals(listOf("Etikett Blüte"), state.labels.map { it.name })
    }

    @Test
    fun `ST-06 an item chosen earlier that is inactive is still known by its name, a deleted one is not`() {
        val old = stockItem("Altes Glas", StockKind.JARS, active = false)
        stock.items.value = listOf(old, big)

        assertEquals("Altes Glas", state.names[old.meta.id])
        assertNull(state.names[UUID(0, 999)])
    }

    @Test
    fun `ST-06 the items of the last filling are offered, only while they exist`() {
        stock.items.value = listOf(big, lid)
        stock.fillings.value = listOf(
            HarvestFilling(testMeta(), UUID(0, 1), LocalDate.parse("2026-10-20"), 10, jarItemId = big.meta.id, lidItemId = lid.meta.id, labelItemId = UUID(0, 999)),
        )

        assertEquals(FillingStockItems(big.meta.id, lid.meta.id, null), state.last)
    }

    @Test
    fun `ST-06 without a filling that names items nothing is offered`() {
        stock.items.value = listOf(big)

        assertNull(state.last)
    }
}
