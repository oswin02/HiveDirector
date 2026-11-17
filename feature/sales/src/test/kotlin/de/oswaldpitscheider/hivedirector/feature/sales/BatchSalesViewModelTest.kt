package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.testing.FakeCustomerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeProductRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSaleRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.batchStock
import de.oswaldpitscheider.hivedirector.core.testing.customer
import de.oswaldpitscheider.hivedirector.core.testing.product
import de.oswaldpitscheider.hivedirector.core.testing.sale
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// SA-11, SA-12: the page of a batch and the page of a customer.
class BatchSalesViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val products = FakeProductRepository()
    private val sales = FakeSaleRepository(products)
    private val customers = FakeCustomerRepository()
    private val honey = FakeHoneyStockRepository()
    private val log = FakeErrorLog()
    private val fillings = de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestFillingRepository()

    private val july = batch("L26A01", "2026-07-10")
    private val august = batch("L26A02", "2026-08-10")
    private val jars = product("Blütenhonig 500 g", jarGrams = 500)
    private val loose = product("Waldhonig lose", jarGrams = null)
    private val shop = customer("Hofladen")
    private val anna = customer("Anna")

    init {
        products.products.value = listOf(jars, loose)
        customers.customers.value = listOf(shop, anna)
        honey.stocks.value = listOf(batchStock(july, jars = mapOf(500 to 6)), batchStock(august, looseGrams = 100))
    }

    private fun viewModel() = BatchSalesViewModel(july.meta.id, honey, sales, products, customers, fillings, log)

    @Test
    fun `SA-11 the page of a batch shows its stock`() {
        assertEquals(mapOf(500 to 6), viewModel().state.value.stock?.jars)
    }

    @Test
    fun `SA-11 the sales of the batch are listed newest first with customer or no customer, product and quantity`() {
        sales.sales.value = listOf(
            sale(jars, july.meta.id, 24, 650, "2026-08-02", shop.meta.id),
            sale(jars, july.meta.id, 6, 800, "2026-08-20"),
            sale(jars, august.meta.id, 9, 800, "2026-08-21", anna.meta.id),
        )

        val rows = viewModel().state.value.sales

        assertEquals(listOf("2026-08-20", "2026-08-02"), rows.map { it.date.toString() })
        assertEquals(listOf(null, "Hofladen"), rows.map { it.customerName })
        assertEquals(listOf("Blütenhonig 500 g", "Blütenhonig 500 g"), rows.map { it.productName })
        assertEquals(listOf(6, 24), rows.map { it.jars })
    }

    @Test
    fun `SA-11 a deleted product or customer is marked and the corrections of the batch are listed`() {
        val gone = product("Weg")
        val goneCustomer = customer("Weg")
        sales.sales.value = listOf(sale(gone, july.meta.id, 3, 700, "2026-08-02", goneCustomer.meta.id))
        val correction = HoneyCorrection(testMeta(), july.meta.id, TODAY, 500, 2, null, HoneyCorrectionReason.BREAKAGE)
        honey.corrections.value = listOf(correction, correction.copy(batchId = august.meta.id))

        val state = viewModel().state.value

        assertTrue(state.sales.single().productDeleted)
        assertTrue(state.sales.single().customerDeleted)
        assertEquals(listOf(correction), state.corrections)
    }

    @Test
    fun `SA-12 the CSV has the sales to customers of the batch and writing it is logged without content`() {
        sales.sales.value = listOf(
            sale(jars, july.meta.id, 24, 650, "2026-08-02", shop.meta.id),
            sale(jars, july.meta.id, 6, 800, "2026-08-20"),
            sale(jars, august.meta.id, 9, 800, "2026-08-21", anna.meta.id),
        )
        val edit = viewModel()

        edit.export(CsvLabels(header = listOf("date", "customer", "address", "product", "quantity", "batch"), jars = { "$it jars" }, kilos = { "$it kg" }))

        val export = edit.state.value.export!!
        assertEquals("batch-L26A01.csv", export.fileName)
        assertEquals(
            listOf("date,customer,address,product,quantity,batch", "2026-08-02,Hofladen,,Blütenhonig 500 g,24 jars,L26A01"),
            export.csv.lines().filter { it.isNotEmpty() },
        )
        edit.shared()
        assertNull(edit.state.value.export)
        assertEquals(listOf(Steps.BATCH_SALES_EXPORTED), log.steps)
    }

    @Test
    fun `SA-11 the page of a customer lists its sales, newest first, with product and batch`() {
        sales.sales.value = listOf(
            sale(jars, july.meta.id, 24, 650, "2026-08-02", shop.meta.id),
            sale(jars, august.meta.id, 12, 650, "2026-08-25", shop.meta.id),
            sale(jars, july.meta.id, 9, 800, "2026-08-21", anna.meta.id),
        )
        harvest().batches.value = listOf(july, august)

        val rows = CustomerSalesViewModel(shop.meta.id, sales, products, customers, harvest()).state.value.sales

        assertEquals(listOf("L26A02", "L26A01"), rows.map { it.batchCode })
        assertEquals(listOf("Blütenhonig 500 g", "Blütenhonig 500 g"), rows.map { it.productName })
        assertEquals("Hofladen", CustomerSalesViewModel(shop.meta.id, sales, products, customers, harvest()).state.value.customerName)
    }

    @Test
    fun `SA-08 the fillings of the batch without a jar size are listed, the newest first, so they can be opened`() {
        fun filling(batch: de.oswaldpitscheider.hivedirector.core.model.HarvestBatch, date: String, jars: Int, size: Int?) =
            de.oswaldpitscheider.hivedirector.core.model.HarvestFilling(testMeta(), batch.meta.id, java.time.LocalDate.parse(date), jars, jarGrams = size)
        val older = filling(july, "2026-07-20", 40, null)
        val newer = filling(july, "2026-08-01", 12, null)
        fillings.fillings.value = listOf(older, filling(july, "2026-07-21", 10, 500), newer, filling(august, "2026-08-02", 9, null))

        assertEquals(listOf(newer, older), viewModel().state.value.unsizedFillings)
    }

    private val harvestRepo = FakeHarvestRepository()
    private fun harvest() = harvestRepo
}
