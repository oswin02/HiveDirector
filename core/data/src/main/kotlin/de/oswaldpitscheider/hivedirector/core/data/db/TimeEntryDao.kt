package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/** TT-01: the time entries of the persons on this device. */
@Dao
interface TimeEntryDao {
    @Query("SELECT * FROM time_entry WHERE deletedAt IS NULL AND date >= :from AND date <= :to ORDER BY date DESC, updatedAt DESC")
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<TimeEntryEntity>>

    @Query("SELECT * FROM time_entry WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveById(id: UUID): Flow<TimeEntryEntity?>

    @Query("SELECT * FROM time_entry WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): TimeEntryEntity?

    @Query("SELECT DISTINCT personId FROM time_entry WHERE deletedAt IS NULL")
    fun observePersons(): Flow<List<UUID>>

    @Insert
    suspend fun insert(entry: TimeEntryEntity)

    @Update
    suspend fun update(entry: TimeEntryEntity)
}
