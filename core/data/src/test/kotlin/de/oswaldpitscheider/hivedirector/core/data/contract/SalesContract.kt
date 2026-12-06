package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomCustomerRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomHarvestRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomProductRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomSaleRepository
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CustomerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ProductInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleLineInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeCustomerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeProductRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSaleRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The cases every [ProductRepository] must pass, the fake as well as Room (ADR 0120). */
abstract class ProductContract {
    protected abstract fun products(): ProductRepository

    private val products by lazy { products() }

    private suspend fun product(name: String = "Blütenhonig 500 g", jarGrams: Int? = 500, price: Int = 800): Product =
        (products.create(ProductInput(name, "Blütenhonig", jarGrams, price, 650)) as WriteResult.Saved).value

    @Test
    fun `SA-01 a product is saved, listed by name ignoring case, changed, made inactive`() = runTest {
        val loose = product("waldhonig lose", jarGrams = null, price = 1_600)
        val jars = product()

        assertEquals(listOf("Blütenhonig 500 g", "waldhonig lose"), products.observeAll().first().map { it.name })
        assertEquals(jars, products.observe(jars.meta.id).first())
        val changed = (products.update(jars.meta.id, ProductInput("Blütenhonig 500 g", "Akazie", 500, 900, null)) as WriteResult.Saved).value
        assertEquals(listOf("Akazie", 900), listOf(changed.honeyType, changed.consumerPriceCents))
        assertNull(changed.retailerPriceCents)
        assertEquals(changed, products.observe(jars.meta.id).first())
        assertFalse((products.setActive(loose.meta.id, false) as WriteResult.Saved).value.active)
        assertEquals(2, products.observeAll().first().size)
    }

    @Test
    fun `SA-01 an invalid product is rejected, and a name another product has is taken, ignoring case`() = runTest {
        product("Honig")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), products.create(ProductInput(" ", null, null, 100, null)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.PRODUCT_NAME_TAKEN)), products.create(ProductInput("HONIG", null, null, 100, null)))
        assertEquals(1, products.observeAll().first().size)
    }

    @Test
    fun `SA-01 a product may keep its name, and the name of a deleted product is free again`() = runTest {
        val honey = product("Honig")
        val other = product("Wachs")
        assertTrue(products.update(honey.meta.id, ProductInput("Honig", null, 500, 900, null)) is WriteResult.Saved)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.PRODUCT_NAME_TAKEN)), products.update(other.meta.id, ProductInput("honig", null, null, 100, null)))

        assertEquals(WriteResult.Saved(Unit), products.delete(honey.meta.id))

        assertTrue(products.create(ProductInput("Honig", null, null, 100, null)) is WriteResult.Saved)
        assertEquals(WriteResult.NotFound, products.delete(honey.meta.id))
        assertEquals(WriteResult.NotFound, products.update(honey.meta.id, ProductInput("X", null, null, 100, null)))
        assertEquals(WriteResult.NotFound, products.setActive(honey.meta.id, false))
    }
}

/** The cases every [CustomerRepository] must pass, the fake as well as Room (ADR 0120). */
abstract class CustomerContract {
    protected abstract fun customers(): CustomerRepository

    private val customers by lazy { customers() }

    private suspend fun customer(name: String = "Hofladen"): Customer = (customers.create(CustomerInput(name, retailer = true)) as WriteResult.Saved).value

    @Test
    fun `SA-02 a customer is saved, listed by name, changed and made inactive`() = runTest {
        val shop = customer("hofladen")
        customer("Anna")

        assertEquals(listOf("Anna", "hofladen"), customers.observeAll().first().map { it.name })
        assertEquals(shop, customers.observe(shop.meta.id).first())
        val changed = (customers.update(shop.meta.id, CustomerInput("Hofladen Brixen", true, "0472 123456", "Domplatz 1", "Freitag")) as WriteResult.Saved).value
        assertEquals(listOf("0472 123456", "Domplatz 1"), listOf(changed.phone, changed.address))
        assertEquals(changed, customers.observe(shop.meta.id).first())
        assertFalse((customers.setActive(shop.meta.id, false) as WriteResult.Saved).value.active)
    }

    @Test
    fun `SA-02 an invalid customer is rejected and nothing changes`() = runTest {
        val shop = customer()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), customers.create(CustomerInput(" ", true)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.PHONE_INVALID)), customers.update(shop.meta.id, CustomerInput("X", true, "ab")))
        assertEquals(listOf(shop), customers.observeAll().first())
    }

    @Test
    fun `SA-02 a deleted customer is gone and cannot be changed`() = runTest {
        val shop = customer()

        assertTrue(customers.delete(shop.meta.id) is WriteResult.Saved)

        assertNull(customers.observe(shop.meta.id).first())
        assertEquals(WriteResult.NotFound, customers.delete(shop.meta.id))
        assertEquals(WriteResult.NotFound, customers.update(shop.meta.id, CustomerInput("X", true)))
        assertEquals(WriteResult.NotFound, customers.setActive(shop.meta.id, false))
    }
}

/** The cases every [SaleRepository] must pass, the fake as well as Room (ADR 0120). The day is [TODAY]. */
abstract class SaleContract {
    protected abstract fun sales(): SaleRepository

    /** The products the lines of a sale name; the fake looks them up here. */
    protected abstract fun products(): ProductRepository

    /** A batch the lines of a sale can name. */
    protected abstract suspend fun newBatch(code: String): UUID

    /** A customer a sale can name. */
    protected abstract suspend fun newCustomer(): UUID

    private val sales by lazy { sales() }
    private val products by lazy { products() }

    private val day = TODAY.minusDays(20)

    private suspend fun product(name: String = "Blütenhonig 500 g", jarGrams: Int? = 500, price: Int = 800): Product =
        (products.create(ProductInput(name, "Blütenhonig", jarGrams, price, 650)) as WriteResult.Saved).value

    private fun line(product: Product, batch: UUID, jars: Int? = 24, grams: Int? = null, price: Int = 650) =
        SaleLineInput(product.meta.id, batch, jars, grams, price)

    private suspend fun create(sale: SaleInput, vararg lines: SaleLineInput): SaleWithLines = (sales.create(sale, lines.toList()) as WriteResult.Saved).value

    @Test
    fun `SA-03 a sale is saved with its lines, the jar size copied from the product, and the total calculated`() = runTest {
        val jars = product()
        val loose = product("Waldhonig lose", jarGrams = null, price = 1_600)
        val batch = newBatch("L26A01")

        val saved = create(SaleInput(day, newCustomer(), "bar"), line(jars, batch), line(loose, batch, jars = null, grams = 2_500, price = 1_600))

        assertEquals(listOf(500, null), saved.lines.map { it.jarGrams })
        assertEquals(15_600L + 4_000L, saved.totalCents)
        assertEquals(saved, sales.observe(saved.sale.meta.id).first())
    }

    @Test
    fun `SA-03 a sale needs a line, a product, a batch and a valid quantity, and no day in the future`() = runTest {
        val jars = product()
        val batch = newBatch("L26A01")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.SALE_EMPTY)), sales.create(SaleInput(day), emptyList()))
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.PRODUCT_NOT_FOUND)),
            sales.create(SaleInput(day), listOf(SaleLineInput(UUID(0, 999), batch, jars = 1, unitPriceCents = 100))),
        )
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SALE_QUANTITY_INVALID)), sales.create(SaleInput(day), listOf(line(jars, batch, jars = null, grams = 500))))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), sales.create(SaleInput(TODAY.plusDays(1)), listOf(line(jars, batch))))
        assertEquals(emptyList<SaleWithLines>(), sales.observeAll().first())
    }

    @Test
    fun `SA-07 a month lists the sales dated in it, the newest first`() = runTest {
        val jars = product()
        val batch = newBatch("L26A01")
        val month = YearMonth.from(TODAY)
        val early = create(SaleInput(month.atDay(2)), line(jars, batch))
        val late = create(SaleInput(month.atDay(14)), line(jars, batch))
        create(SaleInput(month.minusMonths(1).atEndOfMonth()), line(jars, batch))

        val listed = sales.observeMonth(month).first()

        assertEquals(listOf(late.sale.meta.id, early.sale.meta.id), listed.map { it.sale.meta.id })
        assertEquals(3, sales.observeAll().first().size)
    }

    @Test
    fun `SA-03 changing a sale replaces its lines`() = runTest {
        val jars = product()
        val batch = newBatch("L26A01")
        val saved = create(SaleInput(day), line(jars, batch), line(jars, batch, jars = 2))

        val changed = (sales.update(saved.sale.meta.id, SaleInput(day, notes = "geändert"), listOf(line(jars, batch, jars = 5))) as WriteResult.Saved).value

        assertEquals("geändert", changed.sale.notes)
        assertEquals(listOf(5), changed.lines.map { it.jars })
        assertEquals(changed, sales.observe(saved.sale.meta.id).first())
        assertEquals(WriteResult.NotFound, sales.update(UUID(0, 999), SaleInput(day), listOf(line(jars, batch))))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SALE_EMPTY)), sales.update(saved.sale.meta.id, SaleInput(day), emptyList()))
        assertEquals(changed, sales.observe(saved.sale.meta.id).first())
    }

    @Test
    fun `SA-13 deleting a sale deletes its lines, the other sales stay`() = runTest {
        val jars = product()
        val batch = newBatch("L26A01")
        val saved = create(SaleInput(day), line(jars, batch))
        val kept = create(SaleInput(day), line(jars, batch))

        assertTrue(sales.delete(saved.sale.meta.id) is WriteResult.Saved)

        assertNull(sales.observe(saved.sale.meta.id).first())
        assertEquals(listOf(kept.sale.meta.id), sales.observeAll().first().map { it.sale.meta.id })
        assertEquals(WriteResult.NotFound, sales.delete(saved.sale.meta.id))
    }
}

class FakeProductContractTest : ProductContract() {
    override fun products(): ProductRepository = FakeProductRepository()
}

@RunWith(AndroidJUnit4::class)
class RoomProductContractTest : ProductContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun products(): ProductRepository = RoomProductRepository(env.db, env.clock, env.ids, env.devices)
}

class FakeCustomerContractTest : CustomerContract() {
    override fun customers(): CustomerRepository = FakeCustomerRepository()
}

@RunWith(AndroidJUnit4::class)
class RoomCustomerContractTest : CustomerContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun customers(): CustomerRepository = RoomCustomerRepository(env.db, env.clock, env.ids, env.devices)
}

class FakeSaleContractTest : SaleContract() {
    private val products = FakeProductRepository()
    private val sales = FakeSaleRepository(products)

    override fun sales(): SaleRepository = sales

    override fun products(): ProductRepository = products

    // The fake does not check that the batch or the customer exist; those rules stay in the Room test.
    override suspend fun newBatch(code: String): UUID = UUID.randomUUID()

    override suspend fun newCustomer(): UUID = UUID.randomUUID()
}

@RunWith(AndroidJUnit4::class)
class RoomSaleContractTest : SaleContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun sales(): SaleRepository = RoomSaleRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override fun products(): ProductRepository = RoomProductRepository(env.db, env.clock, env.ids, env.devices)

    override suspend fun newBatch(code: String): UUID =
        (RoomHarvestRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.createBatch(HarvestBatchInput(code, TODAY)) as WriteResult.Saved).value.meta.id

    override suspend fun newCustomer(): UUID =
        (RoomCustomerRepository(env.db, env.clock, env.ids, env.devices).create(CustomerInput("Hofladen", true)) as WriteResult.Saved).value.meta.id
}
