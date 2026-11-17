package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.BookingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ExpenseStock
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.BookingSubcategoryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockBookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

class RoomBookingRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : BookingRepository {
    private val bookings = db.bookingDao()
    private val stock = db.stockDao()

    override fun observeMonth(month: YearMonth): Flow<List<Booking>> =
        bookings.observeBetween(month.atDay(1), month.atEndOfMonth()).map { rows -> rows.map { it.toDomain() } }

    override fun observeAll(): Flow<List<Booking>> = bookings.observeLive().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<Booking?> = bookings.observeLiveById(id).map { it?.toDomain() }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeStock(bookingId: UUID): Flow<ExpenseStock?> = bookings.observeLiveById(bookingId).flatMapLatest { row ->
        val stockBookingId = row?.stockBookingId ?: return@flatMapLatest flowOf(null)
        stock.observeVisibleBooking(stockBookingId).map { booking -> booking?.let { ExpenseStock(it.itemId, it.quantityMilli) } }
    }

    // Sorted in Kotlin, because SQLite ignores case for ASCII letters only.
    override fun observeSubcategories(): Flow<List<BookingSubcategory>> = bookings.observeLiveSubcategories().map { rows ->
        rows.map { it.toDomain() }.sortedWith(compareBy({ it.category.ordinal }, { it.name.lowercase() }))
    }

    override suspend fun create(input: BookingInput, expenseStock: ExpenseStock?): WriteResult<Booking> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val stockMeta = expenseStock?.let { stamp.newMeta(ids) }
            val today = stamp.today(zones.zone())
            val stockPart = stockPart(input, expenseStock, stockMeta, today)
            input.toEntity(stamp.newMeta(ids), stockMeta?.id, today)
                .withRules {
                    addAll(stockPart.errors)
                    addAll(subcategoryErrors(input))
                }
                .saveWith {
                    bookings.insert(it.toEntity(syncedVersion = null))
                    stockPart.booking?.let { booking -> stock.insertBooking(booking.toEntity(syncedVersion = null)) }
                }
        }
    }

    override suspend fun update(id: UUID, input: BookingInput, expenseStock: ExpenseStock?): WriteResult<Booking> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = bookings.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val old = row.stockBookingId?.let { stock.findLiveBooking(it) }
            val today = stamp.today(zones.zone())
            // The same item keeps its stock booking, changed in place; another item or none ends it and may start a new one.
            val inPlace = old != null && expenseStock != null && old.itemId == expenseStock.itemId
            val stockMeta = when {
                expenseStock == null -> null
                inPlace -> stamp.touch(old!!.meta.toDomain())
                else -> stamp.newMeta(ids)
            }
            val stockPart = stockPart(input, expenseStock, stockMeta, today)
            input.toEntity(stamp.touch(row.meta.toDomain()), stockMeta?.id, today)
                .withRules {
                    addAll(stockPart.errors)
                    addAll(subcategoryErrors(input))
                }
                .saveWith {
                    bookings.update(it.toEntity(row.meta.syncedVersion))
                    if (old != null && !inPlace) deleteStockBooking(old, stamp)
                    stockPart.booking?.let { booking ->
                        if (inPlace) stock.updateBooking(booking.toEntity(old!!.meta.syncedVersion)) else stock.insertBooking(booking.toEntity(syncedVersion = null))
                    }
                }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = bookings.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val booking = row.toDomain()
            bookings.update(booking.copy(meta = stamp.delete(booking.meta)).toEntity(row.meta.syncedVersion))
            // MO-08: the stock booking the expense made goes with it.
            row.stockBookingId?.let { stock.findLiveBooking(it) }?.let { deleteStockBooking(it, stamp) }
            // MO-05: the receipts share the booking's deletedAt, so they can be restored together (ADR 0010).
            db.attachmentDao().deleteLiveOfBooking(id, stamp.at, stamp.by)
            WriteResult.Saved(Unit)
        }
    }

    override suspend fun createSubcategory(input: BookingSubcategoryInput): WriteResult<BookingSubcategory> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            input.toEntity(stamp.newMeta(ids))
                .withRules { if (subcategoryNameTaken(input.category, input.name, except = null)) add(ValidationError.SUBCATEGORY_NAME_TAKEN) }
                .saveWith { bookings.insertSubcategory(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun renameSubcategory(id: UUID, name: String): WriteResult<BookingSubcategory> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = bookings.findLiveSubcategory(id) ?: return@withTransaction WriteResult.NotFound
            val input = BookingSubcategoryInput(row.toDomain().category, name)
            input.toEntity(stamp.touch(row.meta.toDomain()))
                .withRules { if (subcategoryNameTaken(input.category, name, except = id)) add(ValidationError.SUBCATEGORY_NAME_TAKEN) }
                .saveWith { bookings.updateSubcategory(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun deleteSubcategory(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = bookings.findLiveSubcategory(id) ?: return@withTransaction WriteResult.NotFound
            val subcategory = row.toDomain()
            bookings.updateSubcategory(subcategory.copy(meta = stamp.delete(subcategory.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    /** What the stock booking of an expense is, and what is wrong with it (MO-08, ST-07). */
    private class StockPart(val booking: StockBooking?, val errors: Set<ValidationError>)

    private suspend fun stockPart(input: BookingInput, expenseStock: ExpenseStock?, meta: de.oswaldpitscheider.hivedirector.core.model.RecordMeta?, today: LocalDate): StockPart {
        if (expenseStock == null || meta == null) return StockPart(null, emptySet())
        val errors = linkedSetOf<ValidationError>()
        val allowed = input.type == BookingType.EXPENSE && input.category in STOCK_CATEGORIES
        if (!allowed) errors += ValidationError.EXPENSE_STOCK_NOT_ALLOWED
        val item = stock.findLiveItem(expenseStock.itemId)?.toDomain()
        if (item == null) {
            errors += ValidationError.STOCK_ITEM_NOT_FOUND
            return StockPart(null, errors)
        }
        if (expenseStock.quantityMilli <= 0) errors += ValidationError.QUANTITY_ZERO
        val result = StockBookingInput(item.meta.id, input.date, expenseStock.quantityMilli.coerceAtLeast(1_000), StockReason.PURCHASE, notes = null)
            .toEntity(meta, item.unit, today)
        if (expenseStock.quantityMilli > 0) {
            when (result) {
                is Validated.Invalid -> errors += result.errors - ValidationError.DATE_IN_FUTURE
                is Validated.Valid -> Unit
            }
        }
        val booking = StockBooking(meta, item.meta.id, input.date, expenseStock.quantityMilli, StockReason.PURCHASE)
        return StockPart(booking.takeIf { errors.isEmpty() }, errors)
    }

    private suspend fun subcategoryErrors(input: BookingInput): Set<ValidationError> {
        val id = input.subcategoryId ?: return emptySet()
        val row = bookings.findLiveSubcategory(id)
        return if (row == null || row.toDomain().category != input.category) setOf(ValidationError.SUBCATEGORY_INVALID) else emptySet()
    }

    private suspend fun subcategoryNameTaken(category: BookingCategory, name: String, except: UUID?): Boolean {
        val wanted = name.trim().lowercase()
        return bookings.liveSubcategories().map { it.toDomain() }.any { it.meta.id != except && it.category == category && it.name.lowercase() == wanted }
    }

    private suspend fun deleteStockBooking(row: de.oswaldpitscheider.hivedirector.core.data.db.StockBookingEntity, stamp: RecordStamp) {
        val booking = row.toDomain()
        stock.updateBooking(booking.copy(meta = stamp.delete(booking.meta)).toEntity(row.meta.syncedVersion))
    }

    private companion object {
        /** MO-08: the categories of expenses that can book into the stock. */
        val STOCK_CATEGORIES = setOf(BookingCategory.MATERIAL, BookingCategory.FEED, BookingCategory.TREATMENT)
    }
}
