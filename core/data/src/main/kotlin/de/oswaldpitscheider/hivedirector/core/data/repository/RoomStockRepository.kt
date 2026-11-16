package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockEntry
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockLevels
import de.oswaldpitscheider.hivedirector.core.model.repository.FillingStockItems
import de.oswaldpitscheider.hivedirector.core.model.repository.StockHistoryLine
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.StockSummary
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.StockBookingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.StockItemInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomStockRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : StockRepository {
    private val stock = db.stockDao()

    // Sorted in Kotlin, because SQLite ignores case for ASCII letters only.
    override fun observeSummaries(): Flow<List<StockSummary>> =
        combine(stock.observeLiveItems(), stock.observeVisibleBookings(), db.harvestFillingDao().observeAllLive()) { items, bookings, fillings ->
            val domainBookings = bookings.map { it.toDomain() }
            val domainFillings = fillings.map { it.toDomain() }
            items.map { it.toDomain() }
                .map { StockSummary(it, StockLevels.levelOf(it, domainBookings, domainFillings)) }
                .sortedBy { it.item.name.lowercase() }
        }

    override fun observeItem(id: UUID): Flow<StockSummary?> = observeSummaries().map { list -> list.firstOrNull { it.item.meta.id == id } }

    override fun observeHistory(id: UUID): Flow<List<StockHistoryLine>> = combine(
        stock.observeLiveItem(id),
        stock.observeVisibleBookings(),
        db.harvestFillingDao().observeAllLive(),
        db.harvestBatchDao().observeLive(),
        db.bookingDao().observeStockBookingIds(),
    ) { item, bookings, fillings, batches, fromExpenses ->
        val codes = batches.associate { it.meta.id to it.code }
        val madeByExpense = fromExpenses.toSet()
        if (item == null) {
            emptyList()
        } else {
            StockLevels.history(item.toDomain(), bookings.map { it.toDomain() }, fillings.map { it.toDomain() }).map { entry ->
                StockHistoryLine(
                    entry,
                    (entry as? StockEntry.Filling)?.let { codes[it.filling.batchId] },
                    fromExpense = (entry as? StockEntry.Manual)?.booking?.meta?.id in madeByExpense,
                )
            }
        }
    }

    override fun observeLastFillingItems(): Flow<FillingStockItems?> = db.harvestFillingDao().observeAllLive().map { rows ->
        // Newest first by date, then by insertion, as the query orders them.
        rows.firstOrNull { it.jarItemId != null || it.lidItemId != null || it.labelItemId != null }
            ?.let { FillingStockItems(it.jarItemId, it.lidItemId, it.labelItemId) }
    }

    override fun observeBooking(id: UUID): Flow<StockBooking?> = stock.observeVisibleBooking(id).map { it?.toDomain() }

    override suspend fun createItem(input: StockItemInput): WriteResult<StockItem> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            input.toEntity(stamp.newMeta(ids), active = true)
                .withRules { if (nameTaken(input.name, except = null)) add(ValidationError.STOCK_NAME_TAKEN) }
                .saveWith { stock.insertItem(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun updateItem(id: UUID, input: StockItemInput): WriteResult<StockItem> = change(id) { row, stamp ->
        input.toEntity(stamp.touch(row.meta.toDomain()), row.active).withRules {
            if (nameTaken(input.name, except = id)) add(ValidationError.STOCK_NAME_TAKEN)
            val kindChanged = input.kind?.code != row.kind || input.unit?.code != row.unit
            if (kindChanged && stock.usesOf(id) > 0) add(ValidationError.STOCK_KIND_LOCKED)
        }
    }

    override suspend fun setActive(id: UUID, active: Boolean): WriteResult<StockItem> = change(id) { row, stamp ->
        val item = row.toDomain()
        StockItemInput(item.name, item.kind, item.unit, item.minimumMilli, item.place, item.notes).toEntity(stamp.touch(item.meta), active)
    }

    override suspend fun deleteItem(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = stock.findLiveItem(id) ?: return@withTransaction WriteResult.NotFound
            val item = row.toDomain()
            stock.updateItem(item.copy(meta = stamp.delete(item.meta)).toEntity(row.meta.syncedVersion))
            // ST-12: the bookings share the item's deletedAt, so they can be restored together (ADR 0010).
            stock.deleteLiveBookingsOfItem(id, stamp.at, stamp.by)
            WriteResult.Saved(Unit)
        }
    }

    override suspend fun book(input: StockBookingInput): WriteResult<StockBooking> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val unit = stock.findLiveItem(input.itemId)?.toDomain()?.unit ?: return@withTransaction WriteResult.Rejected(setOf(ValidationError.STOCK_ITEM_NOT_FOUND))
            input.toEntity(stamp.newMeta(ids), unit, stamp.today(zones.zone())).saveWith { stock.insertBooking(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun updateBooking(id: UUID, input: StockBookingInput): WriteResult<StockBooking> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = stock.findLiveBooking(id) ?: return@withTransaction WriteResult.NotFound
            if (db.bookingDao().countOfStockBooking(id) > 0) return@withTransaction WriteResult.Rejected(setOf(ValidationError.STOCK_BOOKING_FROM_EXPENSE))
            // A booking stays with its item.
            val unit = stock.findLiveItem(row.itemId)?.toDomain()?.unit ?: return@withTransaction WriteResult.NotFound
            input.copy(itemId = row.itemId).toEntity(stamp.touch(row.meta.toDomain()), unit, stamp.today(zones.zone()))
                .saveWith { stock.updateBooking(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun deleteBooking(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = stock.findLiveBooking(id) ?: return@withTransaction WriteResult.NotFound
            if (db.bookingDao().countOfStockBooking(id) > 0) return@withTransaction WriteResult.Rejected(setOf(ValidationError.STOCK_BOOKING_FROM_EXPENSE))
            val booking = row.toDomain()
            stock.updateBooking(booking.copy(meta = stamp.delete(booking.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun change(
        id: UUID,
        build: suspend (row: de.oswaldpitscheider.hivedirector.core.data.db.StockItemEntity, stamp: RecordStamp) -> de.oswaldpitscheider.hivedirector.core.model.validation.Validated<StockItem>,
    ): WriteResult<StockItem> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = stock.findLiveItem(id) ?: return@withTransaction WriteResult.NotFound
            build(row, stamp).saveWith { stock.updateItem(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    /** ST-01: another live item has this name, ignoring case. */
    private suspend fun nameTaken(name: String, except: UUID?): Boolean {
        val wanted = name.trim().lowercase()
        return stock.liveItems().any { it.meta.id != except && it.name.lowercase() == wanted }
    }
}
