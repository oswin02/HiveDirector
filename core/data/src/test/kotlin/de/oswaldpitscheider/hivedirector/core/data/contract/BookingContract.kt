package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomBookingRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomStockRepository
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockEntry
import de.oswaldpitscheider.hivedirector.core.model.repository.BookingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ExpenseStock
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingSubcategoryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockBookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockItemInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeBookingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.time.LocalDate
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

/**
 * The cases every [BookingRepository] must pass, the fake as well as Room (ADR 0120): bookings, subcategories and the stock
 * booking of an expense. The day is [TODAY].
 */
abstract class BookingContract {
    protected abstract fun repository(): BookingRepository

    /** The stock the expenses book into. */
    protected abstract fun stockRepository(): StockRepository

    private val bookings by lazy { repository() }
    private val stock by lazy { stockRepository() }

    private val day = TODAY.minusDays(20)

    private fun expense(
        category: BookingCategory = BookingCategory.MATERIAL,
        cents: Int = 12_000,
        date: LocalDate = day,
        sub: UUID? = null,
        type: BookingType = BookingType.EXPENSE,
    ) = BookingInput(type, date, category, sub, cents, vatPermille = null, description = "Huber", notes = null)

    private suspend fun saved(input: BookingInput, stockOf: ExpenseStock? = null): Booking = (bookings.create(input, stockOf) as WriteResult.Saved).value

    private suspend fun item(name: String = "Glas 500 g", kind: StockKind = StockKind.JARS, unit: StockUnit = StockUnit.PIECE): StockItem =
        (stock.createItem(StockItemInput(name, kind, unit)) as WriteResult.Saved).value

    private suspend fun level(item: StockItem) = stock.observeItem(item.meta.id).first()?.levelMilli

    private suspend fun subcategory(category: BookingCategory, name: String): BookingSubcategory =
        (bookings.createSubcategory(BookingSubcategoryInput(category, name)) as WriteResult.Saved).value

    @Test
    fun `MO-01 a booking is saved and invalid ones are rejected`() = runTest {
        val booking = saved(expense())

        assertEquals(booking, bookings.observe(booking.meta.id).first())
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), bookings.create(expense(date = TODAY.plusDays(1)), null))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.AMOUNT_NOT_POSITIVE)), bookings.create(expense(cents = 0), null))
        assertEquals(1, bookings.observeAll().first().size)
    }

    @Test
    fun `MO-06 a month lists the bookings dated in it, the newest first`() = runTest {
        val month = YearMonth.from(TODAY)
        val early = saved(expense(date = month.atDay(2)))
        val late = saved(expense(date = month.atDay(14)))
        saved(expense(date = month.minusMonths(1).atEndOfMonth()))
        saved(expense(date = month.atDay(10)))

        val listed = bookings.observeMonth(month).first()

        assertEquals(listOf(late.date, month.atDay(10), early.date), listed.map { it.date })
        assertEquals(4, bookings.observeAll().first().size)
    }

    @Test
    fun `MO-01 an update changes the booking, a delete hides it`() = runTest {
        val booking = saved(expense())

        val changed = (bookings.update(booking.meta.id, expense(cents = 9_900), null) as WriteResult.Saved).value
        assertEquals(booking.meta.id, changed.meta.id)
        assertEquals(9_900, changed.amountCents)
        assertEquals(changed, bookings.observe(booking.meta.id).first())

        assertTrue(bookings.delete(booking.meta.id) is WriteResult.Saved)
        assertNull(bookings.observe(booking.meta.id).first())
        assertEquals(WriteResult.NotFound, bookings.delete(booking.meta.id))
        assertEquals(WriteResult.NotFound, bookings.update(booking.meta.id, expense(), null))
    }

    @Test
    fun `MO-02 income takes the categories of income only`() = runTest {
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.CATEGORY_TYPE_MISMATCH)),
            bookings.create(expense(category = BookingCategory.MATERIAL, type = BookingType.INCOME), null),
        )
        assertTrue(bookings.create(expense(category = BookingCategory.WAX, type = BookingType.INCOME), null) is WriteResult.Saved)
    }

    @Test
    fun `MO-03 subcategories are listed by category and name, unique within a category ignoring case`() = runTest {
        val jars = subcategory(BookingCategory.MATERIAL, "Gläser")
        subcategory(BookingCategory.FEED, "Sirup")
        subcategory(BookingCategory.MATERIAL, "Deckel")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.SUBCATEGORY_NAME_TAKEN)), bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.MATERIAL, "gläser")))
        assertTrue(bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.FEED, "Gläser")) is WriteResult.Saved)
        val list = bookings.observeSubcategories().first()
        assertEquals(listOf("Deckel", "Gläser", "Gläser", "Sirup"), list.map { it.name })
        assertEquals(BookingCategory.MATERIAL, list.first { it.meta.id == jars.meta.id }.category)
    }

    @Test
    fun `MO-03 a subcategory is renamed, and may keep its own name`() = runTest {
        val jars = subcategory(BookingCategory.MATERIAL, "Gläser")
        subcategory(BookingCategory.MATERIAL, "Deckel")

        val renamed = (bookings.renameSubcategory(jars.meta.id, "Honiggläser") as WriteResult.Saved).value
        assertEquals(listOf("Honiggläser", BookingCategory.MATERIAL), listOf(renamed.name, renamed.category))
        assertTrue(bookings.renameSubcategory(jars.meta.id, "Honiggläser") is WriteResult.Saved)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SUBCATEGORY_NAME_TAKEN)), bookings.renameSubcategory(jars.meta.id, "deckel"))
        assertEquals(WriteResult.NotFound, bookings.renameSubcategory(UUID(0, 999), "x"))
    }

    @Test
    fun `MO-03 a booking names a live subcategory of its own category only`() = runTest {
        val jars = subcategory(BookingCategory.MATERIAL, "Gläser")

        assertTrue(bookings.create(expense(sub = jars.meta.id), null) is WriteResult.Saved)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SUBCATEGORY_INVALID)), bookings.create(expense(category = BookingCategory.FEED, sub = jars.meta.id), null))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SUBCATEGORY_INVALID)), bookings.create(expense(sub = UUID(0, 999)), null))
    }

    @Test
    fun `MO-03 deleting a subcategory leaves its bookings with the category and the old reference`() = runTest {
        val jars = subcategory(BookingCategory.MATERIAL, "Gläser")
        val booking = saved(expense(sub = jars.meta.id))

        assertTrue(bookings.deleteSubcategory(jars.meta.id) is WriteResult.Saved)

        assertEquals(emptyList<BookingSubcategory>(), bookings.observeSubcategories().first())
        assertEquals(listOf(BookingCategory.MATERIAL, jars.meta.id), bookings.observe(booking.meta.id).first()!!.let { listOf(it.category, it.subcategoryId) })
        assertEquals(WriteResult.NotFound, bookings.deleteSubcategory(jars.meta.id))
    }

    @Test
    fun `MO-08 ST-07 an expense of material books its quantity into the stock of the item`() = runTest {
        val jars = item()

        val booking = saved(expense(), ExpenseStock(jars.meta.id, 240_000))

        assertEquals(240_000, level(jars))
        assertEquals(ExpenseStock(jars.meta.id, 240_000), bookings.observeStock(booking.meta.id).first())
        val history = stock.observeHistory(jars.meta.id).first().single().entry as StockEntry.Manual
        assertEquals(listOf(day, 240_000, StockReason.PURCHASE), listOf(history.booking.date, history.booking.quantityMilli, history.booking.reason))
    }

    @Test
    fun `MO-08 an expense without stock books nothing, and observeStock is empty`() = runTest {
        val jars = item()
        val booking = saved(expense())

        assertEquals(0, level(jars))
        assertNull(bookings.observeStock(booking.meta.id).first())
    }

    @Test
    fun `MO-08 changing the expense changes its stock booking`() = runTest {
        val jars = item()
        val booking = saved(expense(), ExpenseStock(jars.meta.id, 240_000))

        bookings.update(booking.meta.id, expense(date = day.plusDays(2)), ExpenseStock(jars.meta.id, 100_000))

        assertEquals(100_000, level(jars))
        assertEquals(1, stock.observeHistory(jars.meta.id).first().size)
        assertEquals(ExpenseStock(jars.meta.id, 100_000), bookings.observeStock(booking.meta.id).first())
    }

    @Test
    fun `MO-08 choosing another item moves the stock booking to it`() = runTest {
        val jars = item("Glas")
        val lids = item("Deckel", StockKind.LIDS)
        val booking = saved(expense(), ExpenseStock(jars.meta.id, 240_000))

        bookings.update(booking.meta.id, expense(), ExpenseStock(lids.meta.id, 240_000))

        assertEquals(0, level(jars))
        assertEquals(240_000, level(lids))
    }

    @Test
    fun `MO-08 taking the stock away from an expense deletes its stock booking`() = runTest {
        val jars = item()
        val booking = saved(expense(), ExpenseStock(jars.meta.id, 240_000))

        val changed = (bookings.update(booking.meta.id, expense(), null) as WriteResult.Saved).value

        assertNull(changed.stockBookingId)
        assertEquals(0, level(jars))
        assertNull(bookings.observeStock(booking.meta.id).first())
    }

    @Test
    fun `MO-08 deleting the expense deletes its stock booking`() = runTest {
        val jars = item()
        val booking = saved(expense(), ExpenseStock(jars.meta.id, 240_000))

        bookings.delete(booking.meta.id)

        assertEquals(0, level(jars))
    }

    @Test
    fun `MO-08 only expenses of material, feed and treatment book into the stock, with a live item and a fitting quantity`() = runTest {
        val jars = item()
        val kilos = item("Futter", StockKind.FEED, StockUnit.KG)

        assertEquals(WriteResult.Rejected(setOf(ValidationError.EXPENSE_STOCK_NOT_ALLOWED)), bookings.create(expense(category = BookingCategory.VEHICLE), ExpenseStock(jars.meta.id, 1_000)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_ITEM_NOT_FOUND)), bookings.create(expense(), ExpenseStock(UUID(0, 999), 1_000)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUANTITY_NOT_WHOLE)), bookings.create(expense(), ExpenseStock(jars.meta.id, 1_500)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUANTITY_ZERO)), bookings.create(expense(), ExpenseStock(jars.meta.id, 0)))
        assertTrue(bookings.create(expense(category = BookingCategory.FEED), ExpenseStock(kilos.meta.id, 12_500)) is WriteResult.Saved)
        assertEquals(1, bookings.observeAll().first().size)
        assertEquals(0, level(jars))
    }

    @Test
    fun `ST-12 a booking an expense made is marked in the history and neither changed nor deleted on its own`() = runTest {
        val jars = item()
        saved(expense(), ExpenseStock(jars.meta.id, 240_000))
        val own = (stock.book(StockBookingInput(jars.meta.id, day, -4_000, StockReason.USE)) as WriteResult.Saved).value

        val history = stock.observeHistory(jars.meta.id).first()
        val fromExpense = history.single { it.fromExpense }

        assertFalse(history.first { (it.entry as? StockEntry.Manual)?.booking?.meta?.id == own.meta.id }.fromExpense)
        val expenseBookingId = (fromExpense.entry as StockEntry.Manual).booking.meta.id
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.STOCK_BOOKING_FROM_EXPENSE)),
            stock.updateBooking(expenseBookingId, StockBookingInput(jars.meta.id, day, 1_000, StockReason.PURCHASE)),
        )
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_BOOKING_FROM_EXPENSE)), stock.deleteBooking(expenseBookingId))
        assertTrue(stock.deleteBooking(own.meta.id) is WriteResult.Saved)
    }
}

class FakeBookingContractTest : BookingContract() {
    private val stock = FakeStockRepository()
    private val bookings = FakeBookingRepository(stock)

    override fun repository(): BookingRepository = bookings

    override fun stockRepository(): StockRepository = stock
}

@RunWith(AndroidJUnit4::class)
class RoomBookingContractTest : BookingContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): BookingRepository = RoomBookingRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override fun stockRepository(): StockRepository = RoomStockRepository(env.db, env.clock, env.ids, env.devices) { env.zone }
}
