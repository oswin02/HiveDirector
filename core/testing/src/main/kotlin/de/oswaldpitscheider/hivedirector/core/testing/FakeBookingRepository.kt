package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.repository.BookingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ExpenseStock
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingSubcategoryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockBookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.YearMonth
import java.util.UUID

/**
 * In-memory bookings with the rules the screens rely on. An expense with [ExpenseStock] books into [stock], as the real
 * repository does (MO-08). Today is [TODAY].
 */
class FakeBookingRepository(private val stock: FakeStockRepository = FakeStockRepository()) : BookingRepository {
    val bookings = MutableStateFlow<List<Booking>>(emptyList())
    val subcategories = MutableStateFlow<List<BookingSubcategory>>(emptyList())
    val deleted = mutableListOf<UUID>()

    override fun observeMonth(month: YearMonth): Flow<List<Booking>> =
        bookings.map { list -> list.filter { YearMonth.from(it.date) == month }.sortedByDescending { it.date } }

    override fun observeAll(): Flow<List<Booking>> = bookings.map { list -> list.sortedByDescending { it.date } }

    override fun observe(id: UUID): Flow<Booking?> = bookings.map { list -> list.find { it.meta.id == id } }

    override fun observeStock(bookingId: UUID): Flow<ExpenseStock?> = combine(bookings, stock.bookings) { list, stockBookings ->
        val stockBookingId = list.find { it.meta.id == bookingId }?.stockBookingId
        stockBookings.find { it.meta.id == stockBookingId }?.let { ExpenseStock(it.itemId, it.quantityMilli) }
    }

    override fun observeSubcategories(): Flow<List<BookingSubcategory>> =
        subcategories.map { list -> list.sortedWith(compareBy({ it.category.ordinal }, { it.name.lowercase() })) }

    override suspend fun create(input: BookingInput, expenseStock: ExpenseStock?): WriteResult<Booking> {
        val stockMeta = expenseStock?.let { testMeta() }
        val errors = rulesOf(input, expenseStock)
        return when (val result = input.toEntity(testMeta(), stockMeta?.id, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors + errors)
            is Validated.Valid ->
                if (errors.isNotEmpty()) {
                    WriteResult.Rejected(errors)
                } else {
                    bookings.value = bookings.value + result.value
                    if (expenseStock != null && stockMeta != null) {
                        stock.bookings.value += StockBooking(stockMeta, expenseStock.itemId, input.date, expenseStock.quantityMilli, StockReason.PURCHASE)
                        stock.fromExpense += stockMeta.id
                    }
                    WriteResult.Saved(result.value)
                }
        }
    }

    override suspend fun update(id: UUID, input: BookingInput, expenseStock: ExpenseStock?): WriteResult<Booking> {
        val existing = bookings.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val errors = rulesOf(input, expenseStock)
        val oldStockId = existing.stockBookingId
        val stockMeta = expenseStock?.let { testMeta() }
        return when (val result = input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), stockMeta?.id, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors + errors)
            is Validated.Valid ->
                if (errors.isNotEmpty()) {
                    WriteResult.Rejected(errors)
                } else {
                    bookings.value = bookings.value.map { if (it.meta.id == id) result.value else it }
                    stock.bookings.value = stock.bookings.value.filterNot { it.meta.id == oldStockId }
                    oldStockId?.let { stock.fromExpense -= it }
                    if (expenseStock != null && stockMeta != null) {
                        stock.bookings.value += StockBooking(stockMeta, expenseStock.itemId, input.date, expenseStock.quantityMilli, StockReason.PURCHASE)
                        stock.fromExpense += stockMeta.id
                    }
                    WriteResult.Saved(result.value)
                }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val existing = bookings.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        bookings.value = bookings.value.filterNot { it.meta.id == id }
        stock.bookings.value = stock.bookings.value.filterNot { it.meta.id == existing.stockBookingId }
        existing.stockBookingId?.let { stock.fromExpense -= it }
        deleted += id
        return WriteResult.Saved(Unit)
    }

    override suspend fun createSubcategory(input: BookingSubcategoryInput): WriteResult<BookingSubcategory> = when (val result = input.toEntity(testMeta())) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid ->
            if (nameTaken(input.category, input.name, null)) {
                WriteResult.Rejected(setOf(ValidationError.SUBCATEGORY_NAME_TAKEN))
            } else {
                subcategories.value = subcategories.value + result.value
                WriteResult.Saved(result.value)
            }
    }

    override suspend fun renameSubcategory(id: UUID, name: String): WriteResult<BookingSubcategory> {
        val existing = subcategories.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = BookingSubcategoryInput(existing.category, name).toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE))) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid ->
                if (nameTaken(existing.category, name, id)) {
                    WriteResult.Rejected(setOf(ValidationError.SUBCATEGORY_NAME_TAKEN))
                } else {
                    subcategories.value = subcategories.value.map { if (it.meta.id == id) result.value else it }
                    WriteResult.Saved(result.value)
                }
        }
    }

    override suspend fun deleteSubcategory(id: UUID): WriteResult<Unit> {
        if (subcategories.value.none { it.meta.id == id }) return WriteResult.NotFound
        subcategories.value = subcategories.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun rulesOf(input: BookingInput, expenseStock: ExpenseStock?): Set<ValidationError> = buildSet {
        val sub = input.subcategoryId
        if (sub != null && subcategories.value.none { it.meta.id == sub && it.category == input.category }) add(ValidationError.SUBCATEGORY_INVALID)
        if (expenseStock != null) {
            if (input.type != BookingType.EXPENSE || input.category !in setOf(BookingCategory.MATERIAL, BookingCategory.FEED, BookingCategory.TREATMENT)) {
                add(ValidationError.EXPENSE_STOCK_NOT_ALLOWED)
            }
            val item = stock.items.value.find { it.meta.id == expenseStock.itemId }
            if (item == null) {
                add(ValidationError.STOCK_ITEM_NOT_FOUND)
            } else {
                // ST-05: the quantity follows the rules of a stock booking in the unit of the item.
                val booking = StockBookingInput(item.meta.id, input.date, expenseStock.quantityMilli, StockReason.PURCHASE).toEntity(testMeta(), item.unit, TODAY)
                if (booking is Validated.Invalid) addAll(booking.errors - ValidationError.DATE_IN_FUTURE)
            }
        }
    }

    private fun nameTaken(category: BookingCategory, name: String, except: UUID?) =
        subcategories.value.any { it.meta.id != except && it.category == category && it.name.lowercase() == name.trim().lowercase() }
}
