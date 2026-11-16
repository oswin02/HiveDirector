package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** ST-01 to ST-12: the items and bookings of the stock. */
@Dao
interface StockDao {
    @Query("SELECT * FROM stock_item WHERE deletedAt IS NULL")
    fun observeLiveItems(): Flow<List<StockItemEntity>>

    @Query("SELECT * FROM stock_item WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveItem(id: UUID): Flow<StockItemEntity?>

    @Query("SELECT * FROM stock_item WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLiveItem(id: UUID): StockItemEntity?

    @Query("SELECT * FROM stock_item WHERE deletedAt IS NULL")
    suspend fun liveItems(): List<StockItemEntity>

    @Insert
    suspend fun insertItem(row: StockItemEntity)

    @Update
    suspend fun updateItem(row: StockItemEntity)

    @Query("SELECT * FROM stock_booking WHERE " + VISIBLE_STOCK_BOOKING)
    fun observeVisibleBookings(): Flow<List<StockBookingEntity>>

    @Query("SELECT * FROM stock_booking WHERE id = :id AND " + VISIBLE_STOCK_BOOKING)
    fun observeVisibleBooking(id: UUID): Flow<StockBookingEntity?>

    @Query("SELECT * FROM stock_booking WHERE id = :id AND " + VISIBLE_STOCK_BOOKING)
    suspend fun findLiveBooking(id: UUID): StockBookingEntity?

    @Insert
    suspend fun insertBooking(row: StockBookingEntity)

    @Update
    suspend fun updateBooking(row: StockBookingEntity)

    /** ST-02: whether kind and unit of the item are fixed: it has a live booking or a live filling names it. */
    @Query(
        "SELECT (SELECT COUNT(*) FROM stock_booking WHERE itemId = :id AND deletedAt IS NULL) + " +
            "(SELECT COUNT(*) FROM harvest_filling WHERE deletedAt IS NULL AND (jarItemId = :id OR lidItemId = :id OR labelItemId = :id))",
    )
    suspend fun usesOf(id: UUID): Int

    /** ST-12: cascade from a deleted item; every live booking gets the parent's [at]. */
    @Query(
        "UPDATE stock_booking SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE itemId = :itemId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveBookingsOfItem(itemId: UUID, at: Instant, by: UUID)
}
