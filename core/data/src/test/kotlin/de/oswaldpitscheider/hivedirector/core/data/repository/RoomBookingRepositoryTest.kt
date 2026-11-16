package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockEntry
import de.oswaldpitscheider.hivedirector.core.model.repository.ExpenseStock
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingSubcategoryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockBookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockItemInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

// MO-01 to MO-03, MO-08, ST-07, ST-12: income and expenses in the database.
@RunWith(AndroidJUnit4::class)
class RoomBookingRepositoryTest : DatabaseTest() {

    private val bookings by lazy { RoomBookingRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val stock by lazy { RoomStockRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private val day = LocalDate.of(2026, 6, 10)

    private fun expense(
        category: BookingCategory = BookingCategory.MATERIAL,
        cents: Int = 12_000,
        date: LocalDate = day,
        sub: java.util.UUID? = null,
        type: BookingType = BookingType.EXPENSE,
    ) = BookingInput(type, date, category, sub, cents, vatPermille = null, description = "Huber", notes = null)

    private suspend fun saved(input: BookingInput, stockOf: ExpenseStock? = null): Booking = (bookings.create(input, stockOf) as WriteResult.Saved).value

    private suspend fun item(name: String = "Glas 500 g", kind: StockKind = StockKind.JARS, unit: StockUnit = StockUnit.PIECE): StockItem =
        (stock.createItem(StockItemInput(name, kind, unit)) as WriteResult.Saved).value

    @Test
    fun `MO-01 a booking is saved with version 1 and invalid ones are rejected`() = runTest {
        val booking = saved(expense())

        assertEquals(1, booking.meta.version)
        assertEquals(booking, bookings.observe(booking.meta.id).first())
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), bookings.create(expense(date = LocalDate.of(2026, 6, 16))))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.AMOUNT_NOT_POSITIVE)), bookings.create(expense(cents = 0)))
        assertEquals(1, bookings.observeAll().first().size)
    }

    @Test
    fun `MO-06 a month lists the bookings dated in it, the newest first`() = runTest {
        val early = saved(expense(date = LocalDate.of(2026, 6, 2)))
        val late = saved(expense(date = LocalDate.of(2026, 6, 14)))
        saved(expense(date = LocalDate.of(2026, 5, 31)))
        saved(expense(date = LocalDate.of(2026, 6, 10)))

        val june = bookings.observeMonth(YearMonth.of(2026, 6)).first()

        assertEquals(listOf(late.date, LocalDate.of(2026, 6, 10), early.date), june.map { it.date })
        assertEquals(4, bookings.observeAll().first().size)
    }

    @Test
    fun `MO-01 an update changes the booking and increases its version, a delete hides it`() = runTest {
        val booking = saved(expense())
        later()

        val changed = (bookings.update(booking.meta.id, expense(cents = 9_900)) as WriteResult.Saved).value
        assertEquals(listOf(2, 9_900), listOf(changed.meta.version, changed.amountCents))

        assertTrue(bookings.delete(booking.meta.id) is WriteResult.Saved)
        assertNull(bookings.observe(booking.meta.id).first())
        assertEquals(WriteResult.NotFound, bookings.delete(booking.meta.id))
        assertEquals(WriteResult.NotFound, bookings.update(booking.meta.id, expense()))
    }

    @Test
    fun `MO-02 income takes the categories of income only`() = runTest {
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.CATEGORY_TYPE_MISMATCH)),
            bookings.create(expense(category = BookingCategory.MATERIAL, type = BookingType.INCOME)),
        )
        assertTrue(bookings.create(expense(category = BookingCategory.WAX, type = BookingType.INCOME)) is WriteResult.Saved)
    }

    @Test
    fun `MO-03 subcategories are listed by category and name, unique within a category ignoring case`() = runTest {
        val jars = (bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.MATERIAL, "Gläser")) as WriteResult.Saved).value
        bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.FEED, "Sirup"))
        bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.MATERIAL, "Deckel"))

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.SUBCATEGORY_NAME_TAKEN)),
            bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.MATERIAL, "gläser")),
        )
        assertTrue(bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.FEED, "Gläser")) is WriteResult.Saved)
        val list = bookings.observeSubcategories().first()
        assertEquals(listOf("Deckel", "Gläser", "Gläser", "Sirup"), list.map { it.name })
        assertEquals(BookingCategory.MATERIAL, list.first { it.meta.id == jars.meta.id }.category)
    }

    @Test
    fun `MO-03 a subcategory is renamed, and may keep its own name`() = runTest {
        val jars = (bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.MATERIAL, "Gläser")) as WriteResult.Saved).value
        bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.MATERIAL, "Deckel"))
        later()

        val renamed = (bookings.renameSubcategory(jars.meta.id, "Honiggläser") as WriteResult.Saved).value
        assertEquals(listOf(2, "Honiggläser", BookingCategory.MATERIAL), listOf(renamed.meta.version, renamed.name, renamed.category))
        assertTrue(bookings.renameSubcategory(jars.meta.id, "Honiggläser") is WriteResult.Saved)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SUBCATEGORY_NAME_TAKEN)), bookings.renameSubcategory(jars.meta.id, "deckel"))
        assertEquals(WriteResult.NotFound, bookings.renameSubcategory(java.util.UUID(0, 999), "x"))
    }

    @Test
    fun `MO-03 a booking names a live subcategory of its own category only`() = runTest {
        val jars = (bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.MATERIAL, "Gläser")) as WriteResult.Saved).value

        assertTrue(bookings.create(expense(sub = jars.meta.id)) is WriteResult.Saved)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SUBCATEGORY_INVALID)), bookings.create(expense(category = BookingCategory.FEED, sub = jars.meta.id)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.SUBCATEGORY_INVALID)), bookings.create(expense(sub = java.util.UUID(0, 999))))
    }

    @Test
    fun `MO-03 deleting a subcategory leaves its bookings with the category and the old reference`() = runTest {
        val jars = (bookings.createSubcategory(BookingSubcategoryInput(BookingCategory.MATERIAL, "Gläser")) as WriteResult.Saved).value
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

        assertEquals(240_000, stock.observeItem(jars.meta.id).first()?.levelMilli)
        val stockBooking = db.syncDao().allStockBookings().single()
        assertEquals(listOf(day, 240_000, StockReason.PURCHASE.code), listOf(stockBooking.date, stockBooking.quantityMilli, stockBooking.reason))
        assertEquals(stockBooking.meta.id, booking.stockBookingId)
        assertEquals(ExpenseStock(jars.meta.id, 240_000), bookings.observeStock(booking.meta.id).first())
    }

    @Test
    fun `MO-08 an expense without stock books nothing, and observeStock is empty`() = runTest {
        val booking = saved(expense())

        assertEquals(emptyList<Any>(), db.syncDao().allStockBookings())
        assertNull(bookings.observeStock(booking.meta.id).first())
    }

    @Test
    fun `MO-08 changing the expense changes its stock booking in place`() = runTest {
        val jars = item()
        val booking = saved(expense(), ExpenseStock(jars.meta.id, 240_000))
        val before = db.syncDao().allStockBookings().single()
        later()

        val changed = (bookings.update(booking.meta.id, expense(date = LocalDate.of(2026, 6, 12)), ExpenseStock(jars.meta.id, 100_000)) as WriteResult.Saved).value

        val after = db.syncDao().allStockBookings().single()
        assertEquals(before.meta.id, after.meta.id)
        assertEquals(listOf(2, 100_000, LocalDate.of(2026, 6, 12)), listOf(after.meta.version, after.quantityMilli, after.date))
        assertEquals(after.meta.id, changed.stockBookingId)
        assertEquals(100_000, stock.observeItem(jars.meta.id).first()?.levelMilli)
    }

    @Test
    fun `MO-08 choosing another item moves the stock booking to it, the old one is deleted`() = runTest {
        val jars = item("Glas")
        val lids = item("Deckel", StockKind.LIDS)
        val booking = saved(expense(), ExpenseStock(jars.meta.id, 240_000))
        later()

        bookings.update(booking.meta.id, expense(), ExpenseStock(lids.meta.id, 240_000))

        assertEquals(0, stock.observeItem(jars.meta.id).first()?.levelMilli)
        assertEquals(240_000, stock.observeItem(lids.meta.id).first()?.levelMilli)
    }

    @Test
    fun `MO-08 taking the stock away from an expense deletes its stock booking`() = runTest {
        val jars = item()
        val booking = saved(expense(), ExpenseStock(jars.meta.id, 240_000))
        later()

        val changed = (bookings.update(booking.meta.id, expense(), null) as WriteResult.Saved).value

        assertNull(changed.stockBookingId)
        assertEquals(0, stock.observeItem(jars.meta.id).first()?.levelMilli)
        assertNull(bookings.observeStock(booking.meta.id).first())
    }

    @Test
    fun `MO-08 deleting the expense deletes its stock booking`() = runTest {
        val jars = item()
        val booking = saved(expense(), ExpenseStock(jars.meta.id, 240_000))
        later()

        bookings.delete(booking.meta.id)

        assertEquals(0, stock.observeItem(jars.meta.id).first()?.levelMilli)
        assertEquals(listOf(true), db.syncDao().allStockBookings().map { it.meta.deletedAt != null })
    }

    @Test
    fun `MO-08 only expenses of material, feed and treatment book into the stock, with a live item and a fitting quantity`() = runTest {
        val jars = item()
        val kilos = item("Futter", StockKind.FEED, StockUnit.KG)

        assertEquals(WriteResult.Rejected(setOf(ValidationError.EXPENSE_STOCK_NOT_ALLOWED)), bookings.create(expense(category = BookingCategory.VEHICLE), ExpenseStock(jars.meta.id, 1_000)))
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.CATEGORY_TYPE_MISMATCH, ValidationError.EXPENSE_STOCK_NOT_ALLOWED)),
            bookings.create(expense(category = BookingCategory.HONEY_SALES, type = BookingType.EXPENSE), ExpenseStock(jars.meta.id, 1_000)),
        )
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_ITEM_NOT_FOUND)), bookings.create(expense(), ExpenseStock(java.util.UUID(0, 999), 1_000)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUANTITY_NOT_WHOLE)), bookings.create(expense(), ExpenseStock(jars.meta.id, 1_500)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.QUANTITY_ZERO)), bookings.create(expense(), ExpenseStock(jars.meta.id, 0)))
        assertTrue(bookings.create(expense(category = BookingCategory.FEED), ExpenseStock(kilos.meta.id, 12_500)) is WriteResult.Saved)
        assertEquals(1, bookings.observeAll().first().size)
        assertEquals(1, db.syncDao().allStockBookings().size)
    }

    @Test
    fun `ST-12 a booking an expense made is marked in the history and neither changed nor deleted on its own`() = runTest {
        val jars = item()
        saved(expense(), ExpenseStock(jars.meta.id, 240_000))
        val own = (stock.book(StockBookingInput(jars.meta.id, day, -4_000, StockReason.USE)) as WriteResult.Saved).value
        val fromExpense = db.syncDao().allStockBookings().first { it.quantityMilli == 240_000 }.meta.id

        val history = stock.observeHistory(jars.meta.id).first()

        assertEquals(listOf(true), history.filter { (it.entry as? StockEntry.Manual)?.booking?.meta?.id == fromExpense }.map { it.fromExpense })
        assertFalse(history.first { (it.entry as? StockEntry.Manual)?.booking?.meta?.id == own.meta.id }.fromExpense)
        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.STOCK_BOOKING_FROM_EXPENSE)),
            stock.updateBooking(fromExpense, StockBookingInput(jars.meta.id, day, 1_000, StockReason.PURCHASE)),
        )
        assertEquals(WriteResult.Rejected(setOf(ValidationError.STOCK_BOOKING_FROM_EXPENSE)), stock.deleteBooking(fromExpense))
        assertTrue(stock.deleteBooking(own.meta.id) is WriteResult.Saved)
    }
}
