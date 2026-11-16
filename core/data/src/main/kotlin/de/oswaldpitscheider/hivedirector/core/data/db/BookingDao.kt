package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/** MO-01 to MO-08: the bookings and their own subcategories. */
@Dao
interface BookingDao {
    @Query("SELECT * FROM booking WHERE deletedAt IS NULL ORDER BY date DESC, rowid DESC")
    fun observeLive(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM booking WHERE deletedAt IS NULL AND date >= :from AND date <= :to ORDER BY date DESC, rowid DESC")
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<BookingEntity>>

    @Query("SELECT * FROM booking WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveById(id: UUID): Flow<BookingEntity?>

    @Query("SELECT * FROM booking WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): BookingEntity?

    @Insert
    suspend fun insert(row: BookingEntity)

    @Update
    suspend fun update(row: BookingEntity)

    /** ST-12: the stock bookings the live expenses made. */
    @Query("SELECT stockBookingId FROM booking WHERE deletedAt IS NULL AND stockBookingId IS NOT NULL")
    fun observeStockBookingIds(): Flow<List<UUID>>

    @Query("SELECT COUNT(*) FROM booking WHERE stockBookingId = :stockBookingId AND deletedAt IS NULL")
    suspend fun countOfStockBooking(stockBookingId: UUID): Int

    @Query("SELECT * FROM booking_subcategory WHERE deletedAt IS NULL")
    fun observeLiveSubcategories(): Flow<List<BookingSubcategoryEntity>>

    @Query("SELECT * FROM booking_subcategory WHERE deletedAt IS NULL")
    suspend fun liveSubcategories(): List<BookingSubcategoryEntity>

    @Query("SELECT * FROM booking_subcategory WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLiveSubcategory(id: UUID): BookingSubcategoryEntity?

    @Insert
    suspend fun insertSubcategory(row: BookingSubcategoryEntity)

    @Update
    suspend fun updateSubcategory(row: BookingSubcategoryEntity)
}
