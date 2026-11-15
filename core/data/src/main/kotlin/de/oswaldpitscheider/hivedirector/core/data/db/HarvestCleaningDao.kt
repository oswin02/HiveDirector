package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** HQ-13: the cleanings of the extraction room. */
@Dao
interface HarvestCleaningDao {
    @Query("SELECT * FROM harvest_cleaning WHERE deletedAt IS NULL ORDER BY date DESC, rowid DESC")
    fun observeAllLive(): Flow<List<HarvestCleaningEntity>>

    @Query("SELECT * FROM harvest_cleaning WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): HarvestCleaningEntity?

    @Query("SELECT * FROM harvest_cleaning")
    suspend fun all(): List<HarvestCleaningEntity>

    @Insert
    suspend fun insert(row: HarvestCleaningEntity)

    @Update
    suspend fun update(row: HarvestCleaningEntity)
}
