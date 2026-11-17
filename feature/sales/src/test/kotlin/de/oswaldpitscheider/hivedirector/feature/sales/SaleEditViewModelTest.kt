package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeCustomerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeProductRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSaleRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.customer
import de.oswaldpitscheider.hivedirector.core.testing.product
import de.oswaldpitscheider.hivedirector.core.testing.sale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// SA-03, SA-04: the form of a sale with its lines.
class SaleEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val products = FakeProductRepository()
    private val sales = FakeSaleRepository(products)
    private val customers = FakeCustomerRepository()
    private val harvest = FakeHarvestRepository()
    private val honey = FakeHoneyStockRepository()

    private val jars = product("Blütenhonig 500 g", jarGrams = 500, consumerPriceCents = 800, retailerPriceCents = 650)
    private val loose = product("Waldhonig lose", jarGrams = null, consumerPriceCents = 1_600)
    private val plain = product("Akazie 250 g", jarGrams = 250, consumerPriceCents = 500)
    private val inactive = product("Alt", active = false)
    private val july = batch("L26A01", "2026-07-10")
    private val august = batch("L26A02", "2026-08-10")
    private val shop = customer("Hofladen", retailer = true)
    private val anna = customer("Anna")

    init {
        products.products.value = listOf(jars, loose, plain, inactive)
        customers.customers.value = listOf(shop, anna, customer("Alt", active = false))
        harvest.batches.value = listOf(july, august)
    }

    private fun viewModel(id: UUID? = null) = SaleEditViewModel(id, sales, products, customers, harvest, honey, TEST_CLOCK, TEST_ZONE)

    private fun SaleEditViewModel.change(block: SaleForm.() -> SaleForm) = update(state.value.form.block())

    private fun SaleEditViewModel.line(index: Int = 0, block: SaleLineForm.() -> SaleLineForm) =
        update(state.value.form.copy(lines = state.value.form.lines.mapIndexed { i, l -> if (i == index) l.block() else l }))

    @Test
    fun `SA-03 a new sale is for today, without a customer, and has one empty line`() {
        val form = viewModel().state.value.form

        assertEquals(listOf(TODAY, null, 1), listOf(form.date, form.customerId, form.lines.size))
        assertEquals(SaleLineForm(), form.lines.single())
    }

    @Test
    fun `SA-03 the product, the batch, the customer and the products offered are the active ones by name`() {
        val state = viewModel().state.value

        assertEquals(listOf("Akazie 250 g", "Blütenhonig 500 g", "Waldhonig lose"), state.products.map { it.name })
        assertEquals(listOf("Anna", "Hofladen"), state.customers.map { it.second })
        assertEquals(listOf("L26A02", "L26A01"), state.batches.map { it.code })
    }

    @Test
    fun `SA-03 a sale of jars is saved with its line, the price of the product, and the screen closes`() {
        val edit = viewModel()

        edit.chooseProduct(0, jars.meta.id)
        edit.line { copy(batchId = july.meta.id, quantity = "24") }
        edit.save()

        val saved = sales.sales.value.single()
        assertEquals(listOf(500, 24, null, 800), saved.lines.single().let { listOf(it.jarGrams, it.jars, it.grams, it.unitPriceCents) })
        assertEquals(july.meta.id, saved.lines.single().batchId)
        assertEquals(19_200L, saved.totalCents)
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `SA-03 loose honey is typed in kilograms and saved in grams`() {
        val edit = viewModel()

        edit.chooseProduct(0, loose.meta.id)
        edit.line { copy(batchId = july.meta.id, quantity = "2,5") }
        edit.save()

        val line = sales.sales.value.single().lines.single()
        assertEquals(listOf(2_500, null, 1_600), listOf(line.grams, line.jars, line.unitPriceCents))
        assertEquals(4_000L, sales.sales.value.single().totalCents)
    }

    @Test
    fun `SA-04 choosing a product suggests the consumer price, and the retailer price for a retailer`() {
        val edit = viewModel()

        edit.chooseProduct(0, jars.meta.id)
        assertEquals(formatPrice(800), edit.state.value.form.lines.single().price)

        edit.change { copy(customerId = shop.meta.id) }
        assertEquals(formatPrice(650), edit.state.value.form.lines.single().price)

        edit.chooseProduct(0, plain.meta.id)
        assertEquals(formatPrice(500), edit.state.value.form.lines.single().price)
    }

    @Test
    fun `SA-04 changing the customer changes the suggested price, but not one that was typed by hand`() {
        val edit = viewModel()
        edit.chooseProduct(0, jars.meta.id)
        edit.addLine()
        edit.chooseProduct(1, jars.meta.id)
        edit.line(1) { copy(price = "7", priceTyped = true) }

        edit.change { copy(customerId = shop.meta.id) }

        assertEquals(listOf(formatPrice(650), "7"), edit.state.value.form.lines.map { it.price })

        edit.change { copy(customerId = null) }
        assertEquals(listOf(formatPrice(800), "7"), edit.state.value.form.lines.map { it.price })
    }

    @Test
    fun `SA-04 a price typed into the field counts as typed by hand`() {
        val edit = viewModel()
        edit.chooseProduct(0, jars.meta.id)

        edit.setPrice(0, "7,5")
        edit.change { copy(customerId = shop.meta.id) }

        assertEquals("7,5", edit.state.value.form.lines.single().price)
    }

    @Test
    fun `SA-03 lines are added and removed, and one line always stays`() {
        val edit = viewModel()

        edit.addLine()
        edit.addLine()
        assertEquals(3, edit.state.value.form.lines.size)

        edit.removeLine(1)
        assertEquals(2, edit.state.value.form.lines.size)

        edit.removeLine(0)
        edit.removeLine(0)
        assertEquals(1, edit.state.value.form.lines.size)
    }

    @Test
    fun `SA-03 a sale of several lines is saved with all of them`() {
        val edit = viewModel()
        edit.chooseProduct(0, jars.meta.id)
        edit.line(0) { copy(batchId = july.meta.id, quantity = "10") }
        edit.addLine()
        edit.chooseProduct(1, loose.meta.id)
        edit.line(1) { copy(batchId = august.meta.id, quantity = "1") }
        edit.change { copy(customerId = anna.meta.id, notes = "bar bezahlt") }

        edit.save()

        val saved = sales.sales.value.single()
        assertEquals(2, saved.lines.size)
        assertEquals(listOf(anna.meta.id, "bar bezahlt"), listOf(saved.sale.customerId, saved.sale.notes))
        assertEquals(8_000L + 1_600L, saved.totalCents)
    }

    @Test
    fun `SA-03 the total of the lines shows while the form is filled`() {
        val edit = viewModel()

        edit.chooseProduct(0, jars.meta.id)
        edit.line { copy(quantity = "24") }

        assertEquals(19_200L, edit.state.value.totalCents)
        edit.line { copy(quantity = "viel") }
        assertEquals(0L, edit.state.value.totalCents)
    }

    @Test
    fun `SA-03 wrong values show a message at their field and save nothing`() {
        val edit = viewModel()
        edit.change { copy(date = TODAY.plusDays(1)) }

        edit.save()

        assertEquals(mapOf(SaleField.DATE to ValidationError.DATE_IN_FUTURE), edit.state.value.errors)
        assertEquals(
            mapOf(
                LineField.PRODUCT to ValidationError.SALE_LINE_PRODUCT_MISSING,
                LineField.BATCH to ValidationError.SALE_LINE_BATCH_MISSING,
                LineField.QUANTITY to ValidationError.AMOUNT_MISSING,
                LineField.PRICE to ValidationError.AMOUNT_MISSING,
            ),
            edit.state.value.lineErrors[0],
        )
        assertFalse(edit.state.value.closed)
        assertEquals(emptyList<Any>(), sales.sales.value)
    }

    @Test
    fun `SA-03 a quantity that does not fit the product, a bad price and a bad rate are refused at the line`() {
        val edit = viewModel()
        edit.chooseProduct(0, jars.meta.id)
        edit.line { copy(batchId = july.meta.id, quantity = "2,5", price = "viel", vat = "120") }

        edit.save()

        assertEquals(
            mapOf(LineField.QUANTITY to ValidationError.QUANTITY_NOT_WHOLE, LineField.PRICE to ValidationError.NUMBER_INVALID_FORMAT, LineField.VAT to ValidationError.VAT_OUT_OF_RANGE),
            edit.state.value.lineErrors[0],
        )
    }

    @Test
    fun `SA-03 a rate on a line is optional and saved in tenths of a percent`() {
        val edit = viewModel()
        edit.chooseProduct(0, jars.meta.id)
        edit.line { copy(batchId = july.meta.id, quantity = "1", vat = "4,5") }

        edit.save()

        assertEquals(45, sales.sales.value.single().lines.single().vatPermille)
    }

    @Test
    fun `SA-03 a sale is loaded with its lines, changed and deleted after asking`() {
        val existing = sale(jars, july.meta.id, jars = 24, priceCents = 650, date = "2026-10-15", customerId = shop.meta.id)
        sales.sales.value = listOf(existing)

        val edit = viewModel(existing.sale.meta.id)
        val form = edit.state.value.form
        assertEquals(listOf(shop.meta.id, jars.meta.id, july.meta.id, "24", formatPrice(650)), listOf(form.customerId, form.lines.single().productId, form.lines.single().batchId, form.lines.single().quantity, form.lines.single().price))
        assertFalse(edit.state.value.isNew)
        assertTrue(form.lines.single().priceTyped)

        edit.line { copy(quantity = "30") }
        edit.save()
        assertEquals(30, sales.sales.value.single().lines.single().jars)

        val again = viewModel(existing.sale.meta.id)
        again.requestDelete()
        assertTrue(again.state.value.confirmingDelete)
        again.dismissDelete()
        assertFalse(again.state.value.confirmingDelete)
        again.requestDelete()
        again.confirmDelete()
        assertEquals(listOf(existing.sale.meta.id), sales.deleted)
        assertTrue(again.state.value.closed)
    }

    @Test
    fun `SA-03 a loose line is loaded in kilograms`() {
        val line = sale(loose, july.meta.id, jars = 1, priceCents = 1_600)
        val looseSale = line.copy(lines = line.lines.map { it.copy(jars = null, grams = 2_500, jarGrams = null) })
        sales.sales.value = listOf(looseSale)

        val form = viewModel(looseSale.sale.meta.id).state.value.form

        assertEquals(java.text.DecimalFormatSymbols.getInstance().decimalSeparator.let { "2${it}5" }, form.lines.single().quantity)
    }

    @Test
    fun `SA-03 a sale that is gone closes the screen`() {
        assertTrue(viewModel(UUID(0, 999)).state.value.closed)
        assertNull(viewModel().state.value.errors[SaleField.DATE])
    }

    // SA-05: the batch suggested and the warning about the stock.

    private fun stockOf(batch: de.oswaldpitscheider.hivedirector.core.model.HarvestBatch, loose: Long = 0, jars: Map<Int, Int> = emptyMap()) =
        de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock(batch, loose, jars, 0)

    @Test
    fun `SA-05 choosing a product suggests the oldest batch with stock of its jar size`() {
        honey.stocks.value = listOf(stockOf(august, jars = mapOf(500 to 5)), stockOf(july, jars = mapOf(500 to 10)))
        val edit = viewModel()

        edit.chooseProduct(0, jars.meta.id)

        assertEquals(july.meta.id, edit.state.value.form.lines.single().batchId)
    }

    @Test
    fun `SA-05 no batch is suggested without stock, and a batch that was chosen stays`() {
        honey.stocks.value = listOf(stockOf(july, jars = mapOf(250 to 10)), stockOf(august, jars = mapOf(500 to 5)))
        val edit = viewModel()

        edit.chooseProduct(0, jars.meta.id)
        assertEquals(august.meta.id, edit.state.value.form.lines.single().batchId)

        edit.line { copy(batchId = july.meta.id) }
        edit.chooseProduct(0, plain.meta.id)
        assertEquals(july.meta.id, edit.state.value.form.lines.single().batchId)

        val none = viewModel()
        none.chooseProduct(0, loose.meta.id)
        assertNull(none.state.value.form.lines.single().batchId)
    }

    @Test
    fun `SA-05 a line that takes more than the stock shows a warning with the amount on stock, and can be saved`() {
        honey.stocks.value = listOf(stockOf(july, jars = mapOf(500 to 10)))
        val edit = viewModel()
        edit.chooseProduct(0, jars.meta.id)

        edit.line { copy(quantity = "10") }
        assertTrue(edit.state.value.stockWarnings.isEmpty())

        edit.line { copy(quantity = "12") }
        assertEquals(mapOf(0 to 10L), edit.state.value.stockWarnings)
        edit.save()
        assertEquals(1, sales.sales.value.size)
    }

    @Test
    fun `SA-05 the lines of one batch and size are added up for the warning`() {
        honey.stocks.value = listOf(stockOf(july, jars = mapOf(500 to 10)))
        val edit = viewModel()
        edit.chooseProduct(0, jars.meta.id)
        edit.line { copy(quantity = "6") }
        edit.addLine()
        edit.chooseProduct(1, jars.meta.id)
        edit.line(1) { copy(quantity = "6") }

        assertEquals(setOf(0, 1), edit.state.value.stockWarnings.keys)
    }

    @Test
    fun `SA-05 loose honey is compared in grams, and a warning needs a readable quantity`() {
        honey.stocks.value = listOf(stockOf(july, loose = 5_000))
        val edit = viewModel()
        edit.chooseProduct(0, loose.meta.id)

        edit.line { copy(quantity = "4,5") }
        assertTrue(edit.state.value.stockWarnings.isEmpty())
        edit.line { copy(quantity = "5,5") }
        assertEquals(mapOf(0 to 5_000L), edit.state.value.stockWarnings)
        edit.line { copy(quantity = "viel") }
        assertTrue(edit.state.value.stockWarnings.isEmpty())
    }

    @Test
    fun `SA-05 editing a sale compares with the stock without the lines of that sale`() {
        val saved = sale(jars, july.meta.id, jars = 8, priceCents = 800)
        sales.sales.value = listOf(saved)
        honey.stocks.value = listOf(stockOf(july, jars = mapOf(500 to 2)))
        honey.stocksExceptSale = listOf(stockOf(july, jars = mapOf(500 to 10)))

        val edit = viewModel(saved.sale.meta.id)
        assertTrue(edit.state.value.stockWarnings.isEmpty())

        edit.line { copy(quantity = "11") }
        assertEquals(mapOf(0 to 10L), edit.state.value.stockWarnings)
    }

    // SA-13: what a sale shows when a product, a customer or a batch was deleted.

    @Test
    fun `SA-13 a saved sale names what was deleted since`() {
        val gone = product("Weg")
        val goneBatch = batch("L25X", "2025-07-01")
        val goneCustomer = customer("Weg")
        val saved = sale(gone, goneBatch.meta.id, jars = 3, priceCents = 700, customerId = goneCustomer.meta.id)
        sales.sales.value = listOf(saved)

        val state = viewModel(saved.sale.meta.id).state.value

        assertEquals(setOf(gone.meta.id), state.deletedProducts)
        assertEquals(setOf(goneBatch.meta.id), state.deletedBatches)
        assertTrue(state.customerDeleted)
    }

    @Test
    fun `SA-13 nothing is marked deleted for products, batches and customers that exist, also inactive ones`() {
        val saved = sale(inactive, july.meta.id, jars = 3, priceCents = 700, customerId = shop.meta.id)
        sales.sales.value = listOf(saved)

        val state = viewModel(saved.sale.meta.id).state.value

        assertTrue(state.deletedProducts.isEmpty())
        assertTrue(state.deletedBatches.isEmpty())
        assertFalse(state.customerDeleted)
    }

    @Test
    fun `SA-05 the batches of a line list those with stock of its product first, the oldest first, then the others, the newest first`() {
        val june = batch("L26A00", "2026-06-10")
        val may = batch("L26A99", "2026-05-10")
        harvest.batches.value = listOf(july, august, june, may)
        honey.stocks.value = listOf(stockOf(july, jars = mapOf(500 to 10)), stockOf(june, jars = mapOf(500 to 2)), stockOf(august, jars = mapOf(250 to 9)), stockOf(may))
        val edit = viewModel()

        // Without a product every batch is as good as the other: the newest first.
        assertEquals(listOf("L26A02", "L26A01", "L26A00", "L26A99"), edit.state.value.lineBatches.single().map { it.code })

        edit.chooseProduct(0, jars.meta.id)
        assertEquals(listOf("L26A00", "L26A01", "L26A02", "L26A99"), edit.state.value.lineBatches.single().map { it.code })

        edit.addLine()
        edit.chooseProduct(1, plain.meta.id)
        assertEquals(listOf("L26A02", "L26A01", "L26A00", "L26A99"), edit.state.value.lineBatches[1].map { it.code })
        assertEquals(2, edit.state.value.lineBatches.size)
    }
}
