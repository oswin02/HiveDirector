package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/** VL-02: the trips of the persons on this device. */
@Dao
interface TripDao {
    @Query("SELECT * FROM trip WHERE deletedAt IS NULL AND date >= :from AND date <= :to ORDER BY date DESC, updatedAt DESC")
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<TripEntity>>

    @Query("SELECT * FROM trip WHERE deletedAt IS NULL ORDER BY date DESC, updatedAt DESC")
    fun observeAll(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trip WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveById(id: UUID): Flow<TripEntity?>

    @Query("SELECT * FROM trip WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): TripEntity?

    @Insert
    suspend fun insert(trip: TripEntity)

    @Update
    suspend fun update(trip: TripEntity)
}
