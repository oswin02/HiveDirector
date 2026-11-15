package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** HQ-03: the lab analyses of the batches. */
@Dao
interface HarvestAnalysisDao {
    @Query("SELECT * FROM harvest_analysis WHERE batchId = :batchId AND " + VISIBLE_HARVEST_ANALYSIS + " ORDER BY date DESC, rowid DESC")
    fun observeLiveOfBatch(batchId: UUID): Flow<List<HarvestAnalysisEntity>>

    @Query("SELECT * FROM harvest_analysis WHERE " + VISIBLE_HARVEST_ANALYSIS + " ORDER BY date DESC, rowid DESC")
    fun observeAllLive(): Flow<List<HarvestAnalysisEntity>>

    @Query("SELECT * FROM harvest_analysis WHERE id = :id AND " + VISIBLE_HARVEST_ANALYSIS)
    suspend fun findLive(id: UUID): HarvestAnalysisEntity?

    @Query("SELECT * FROM harvest_analysis")
    suspend fun all(): List<HarvestAnalysisEntity>

    @Insert
    suspend fun insert(analysis: HarvestAnalysisEntity)

    @Update
    suspend fun update(analysis: HarvestAnalysisEntity)

    /** Cascade from a deleted batch (HQ-12): every live row gets the parent's [at]. */
    @Query(
        "UPDATE harvest_analysis SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE batchId = :batchId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfBatch(batchId: UUID, at: Instant, by: UUID)
}
