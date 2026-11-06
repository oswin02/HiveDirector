package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface HarvestRemovalDao {
    @Query("SELECT * FROM harvest_removal WHERE deletedAt IS NULL ORDER BY date DESC, updatedAt DESC")
    fun observeLive(): Flow<List<HarvestRemovalEntity>>

    @Query("SELECT * FROM harvest_removal WHERE deletedAt IS NULL AND colonyId = :colonyId ORDER BY date DESC, updatedAt DESC")
    fun observeLiveOfColony(colonyId: UUID): Flow<List<HarvestRemovalEntity>>

    @Query("SELECT * FROM harvest_removal WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): HarvestRemovalEntity?

    @Query("SELECT * FROM harvest_removal WHERE extractionId = :extractionId AND deletedAt IS NULL")
    suspend fun liveOfExtraction(extractionId: UUID): List<HarvestRemovalEntity>

    @Insert
    suspend fun insert(removal: HarvestRemovalEntity)

    @Update
    suspend fun update(removal: HarvestRemovalEntity)
}
