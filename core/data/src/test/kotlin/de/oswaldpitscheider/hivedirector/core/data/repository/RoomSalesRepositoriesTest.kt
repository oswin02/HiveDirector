package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CustomerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ProductInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleLineInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.UUID

// SA-01 to SA-03, SA-07, SA-13: products, customers and sales in the database.
@RunWith(AndroidJUnit4::class)
class RoomSalesRepositoriesTest : DatabaseTest() {

    private val products by lazy { RoomProductRepository(db, clock, ids, devices) }
    private val customers by lazy { RoomCustomerRepository(db, clock, ids, devices) }
    private val sales by lazy { RoomSaleRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val harvest by lazy { RoomHarvestRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private val day = LocalDate.of(2026, 6, 10)

    private suspend fun product(name: String = "Blütenhonig 500 g", jarGrams: Int? = 500, price: Int = 800): Product =
        (products.create(ProductInput(name, "Blütenhonig", jarGrams, price, 650)) as WriteResult.Saved).value

    private suspend fun customer(name: String = "Hofladen"): Customer = (customers.create(CustomerInput(name, retailer = true)) as WriteResult.Saved).value

    private suspend fun batch(code: String = "L26A01"): HarvestBatch = (harvest.createBatch(HarvestBatchInput(code, day)) as WriteResult.Saved).value

    private fun line(product: Product, batch: HarvestBatch, jars: Int? = 24, grams: Int? = null, price: Int = 650) =
        SaleLineInput(product.meta.id, batch.meta.id, jars, grams, price)

    @Test
    fun `SA-01 a product is saved with version 1, listed by name ignoring case, changed, made inactive`() = runTest {
        val loose = product("waldhonig lose", jarGrams = null, price = 1_600)
        val jars = product()

        assertEquals(1, jars.meta.version)
        assertEquals(listOf("Blütenhonig 500 g", "waldhonig lose"), products.observeAll().first().map { it.name })
        later()
        val changed = (products.update(jars.meta.id, ProductInput("Blütenhonig 500 g", "Akazie", 500, 900, null)) as WriteResult.Saved).value
        assertEquals(listOf(2, "Akazie", 900), listOf(changed.meta.version, changed.honeyType, changed.consumerPriceCents))
        assertNull(changed.retailerPriceCents)
        assertEquals(false, (products.setActive(loose.meta.id, false) as WriteResult.Saved).value.active)
    }

    @Test
    fun `SA-01 an invalid product is rejected, and a name another live product has is taken, ignoring case`() = runTest {
        product("Honig")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), products.create(ProductInput(" ", null, null, 100, null)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.PRODUCT_NAME_TAKEN)), products.create(ProductInput("HONIG", null, null, 100, null)))
        assertEquals(1, products.observeAll().first().size)
    }

    @Test
    fun `SA-01 a product may keep its name, and the name of a deleted product is free again`() = runTest {
        val honey = product("Honig")
        assertTrue(products.update(honey.meta.id, ProductInput("Honig", null, 500, 900, null)) is WriteResult.Saved)

        products.delete(honey.meta.id)

        assertTrue(products.create(ProductInput("Honig", null, null, 100, null)) is WriteResult.Saved)
        assertEquals(WriteResult.NotFound, products.delete(honey.meta.id))
    }

    @Test
    fun `SA-02 a customer is saved, listed by name, changed, made inactive and deleted`() = runTest {
        val shop = customer("hofladen")
        customer("Anna")

        assertEquals(listOf("Anna", "hofladen"), customers.observeAll().first().map { it.name })
        later()
        val changed = (customers.update(shop.meta.id, CustomerInput("Hofladen Brixen", true, "0472 123456", "Domplatz 1", "Freitag")) as WriteResult.Saved).value
        assertEquals(listOf(2, "0472 123456", "Domplatz 1"), listOf(changed.meta.version, changed.phone, changed.address))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.PHONE_INVALID)), customers.update(shop.meta.id, CustomerInput("X", true, "ab")))
        assertEquals(false, (customers.setActive(shop.meta.id, false) as WriteResult.Saved).value.active)
        assertTrue(customers.delete(shop.meta.id) is WriteResult.Saved)
        assertNull(customers.observe(shop.meta.id).first())
    }

    @Test
    fun `SA-03 a sale is saved with its lines, the jar size copied from the product, and the total calculated`() = runTest {
        val jars = product()
        val loose = product("Waldhonig lose", jarGrams = null, price = 1_600)
        val b = batch()
        val shop = customer()

        val saved = (sales.create(SaleInput(day, shop.meta.id, "bar"), listOf(line(jars, b), line(loose, b, jars = null, grams = 2_500, price = 1_600))) as WriteResult.Saved).value

        assertEquals(1, saved.sale.meta.version)
        assertEquals(listOf(500, null), saved.lines.map { it.jarGrams })
        assertEquals(15_600L + 4_000L, saved.totalCents)
        assertEquals(saved, sales.observe(saved.sale.meta.id).first())
    }

    @Test
    fun `SA-03 a sale needs a line, a live customer if one is named, a live product and a live batch`() = runTest {
        val jars = product()
        val b = batch()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.SALE_EMPTY)), sales.create(SaleInput(day), emptyList()))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.CUSTOMER_NOT_FOUND)), sales.create(SaleInput(day, UUID(0, 999)), listOf(line(jars, b))))
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.PRODUCT_NOT_FOUND)),
            sales.create(SaleInput(day), listOf(SaleLineInput(UUID(0, 999), b.meta.id, jars = 1, unitPriceCents = 100))),
        )
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.BATCH_NOT_FOUND)),
            sales.create(SaleInput(day), listOf(SaleLineInput(jars.meta.id, UUID(0, 999), jars = 1, unitPriceCents = 100))),
        )
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SALE_QUANTITY_INVALID)), sales.create(SaleInput(day), listOf(line(jars, b, jars = null, grams = 500))))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), sales.create(SaleInput(LocalDate.of(2026, 6, 16)), listOf(line(jars, b))))
        assertEquals(emptyList<SaleWithLines>(), sales.observeAll().first())
        assertEquals(emptyList<Any>(), db.syncDao().allSaleLines())
    }

    @Test
    fun `SA-07 a month lists the sales dated in it, the newest first`() = runTest {
        val jars = product()
        val b = batch()
        val early = (sales.create(SaleInput(LocalDate.of(2026, 6, 2)), listOf(line(jars, b))) as WriteResult.Saved).value
        val late = (sales.create(SaleInput(LocalDate.of(2026, 6, 14)), listOf(line(jars, b))) as WriteResult.Saved).value
        sales.create(SaleInput(LocalDate.of(2026, 5, 31)), listOf(line(jars, b)))

        val june = sales.observeMonth(YearMonth.of(2026, 6)).first()

        assertEquals(listOf(late.sale.meta.id, early.sale.meta.id), june.map { it.sale.meta.id })
        assertEquals(3, sales.observeAll().first().size)
    }

    @Test
    fun `SA-03 changing a sale replaces its lines and increases its version`() = runTest {
        val jars = product()
        val b = batch()
        val saved = (sales.create(SaleInput(day), listOf(line(jars, b), line(jars, b, jars = 2))) as WriteResult.Saved).value
        later()

        val changed = (sales.update(saved.sale.meta.id, SaleInput(day, notes = "geändert"), listOf(line(jars, b, jars = 5))) as WriteResult.Saved).value

        assertEquals(listOf(2, "geändert"), listOf(changed.sale.meta.version, changed.sale.notes))
        assertEquals(listOf(5), changed.lines.map { it.jars })
        assertEquals(changed, sales.observe(saved.sale.meta.id).first())
        assertEquals(WriteResult.NotFound, sales.update(UUID(0, 999), SaleInput(day), listOf(line(jars, b))))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SALE_EMPTY)), sales.update(saved.sale.meta.id, SaleInput(day), emptyList()))
    }

    @Test
    fun `SA-13 deleting a sale deletes its lines with the same time, and they are hidden`() = runTest {
        val jars = product()
        val b = batch()
        val saved = (sales.create(SaleInput(day), listOf(line(jars, b))) as WriteResult.Saved).value
        val kept = (sales.create(SaleInput(day), listOf(line(jars, b))) as WriteResult.Saved).value
        later()

        assertTrue(sales.delete(saved.sale.meta.id) is WriteResult.Saved)

        assertNull(sales.observe(saved.sale.meta.id).first())
        assertEquals(listOf(kept.sale.meta.id), sales.observeAll().first().map { it.sale.meta.id })
        val saleDeleted = db.syncDao().allSales().first { it.meta.id == saved.sale.meta.id }.meta.deletedAt
        val lineDeleted = db.syncDao().allSaleLines().first { it.saleId == saved.sale.meta.id }.meta.deletedAt
        assertEquals(saleDeleted, lineDeleted)
        assertEquals(WriteResult.NotFound, sales.delete(saved.sale.meta.id))
    }

    @Test
    fun `SA-13 a sale keeps its lines when the product, the customer or the batch is deleted`() = runTest {
        val jars = product()
        val shop = customer()
        val b = batch()
        val saved = (sales.create(SaleInput(day, shop.meta.id), listOf(line(jars, b))) as WriteResult.Saved).value

        products.delete(jars.meta.id)
        customers.delete(shop.meta.id)
        harvest.deleteBatch(b.meta.id)

        val read = sales.observe(saved.sale.meta.id).first()!!
        assertEquals(1, read.lines.size)
        assertEquals(shop.meta.id, read.sale.customerId)
        assertEquals(15_600L, read.totalCents)
    }

    @Test
    fun `SA-07 the lines are read for the sales of the month or the one sale only, not all lines of all years`() = runTest {
        val product = product()
        val batch = batch()
        val june = (sales.create(SaleInput(day), listOf(line(product, batch, jars = 3), line(product, batch, jars = 4))) as WriteResult.Saved).value
        val may = (sales.create(SaleInput(day.minusMonths(1)), listOf(line(product, batch, jars = 9))) as WriteResult.Saved).value
        val dao = db.salesDao()

        assertEquals(listOf(3, 4), dao.observeVisibleLinesBetween(day.withDayOfMonth(1), day.withDayOfMonth(30)).first().map { it.jars })
        assertEquals(listOf(9), dao.observeVisibleLinesOfSale(may.sale.meta.id).first().map { it.jars })

        // What the screens see stays the same.
        assertEquals(listOf(june.sale.meta.id), sales.observeMonth(YearMonth.from(day)).first().map { it.sale.meta.id })
        assertEquals(2, sales.observeMonth(YearMonth.from(day)).first().single().lines.size)
        assertEquals(1, sales.observe(may.sale.meta.id).first()!!.lines.size)
        sales.delete(june.sale.meta.id)
        assertTrue(dao.observeVisibleLinesBetween(day.withDayOfMonth(1), day.withDayOfMonth(30)).first().isEmpty())
    }
}
