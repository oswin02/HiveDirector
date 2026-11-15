package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** HQ-07: the fillings of the batches. */
@Dao
interface HarvestFillingDao {
    @Query("SELECT * FROM harvest_filling WHERE batchId = :batchId AND " + VISIBLE_HARVEST_FILLING + " ORDER BY date DESC, rowid DESC")
    fun observeLiveOfBatch(batchId: UUID): Flow<List<HarvestFillingEntity>>

    @Query("SELECT * FROM harvest_filling WHERE " + VISIBLE_HARVEST_FILLING + " ORDER BY date DESC, rowid DESC")
    fun observeAllLive(): Flow<List<HarvestFillingEntity>>

    @Query("SELECT * FROM harvest_filling WHERE id = :id AND " + VISIBLE_HARVEST_FILLING)
    suspend fun findLive(id: UUID): HarvestFillingEntity?

    @Query("SELECT * FROM harvest_filling")
    suspend fun all(): List<HarvestFillingEntity>

    @Insert
    suspend fun insert(row: HarvestFillingEntity)

    @Update
    suspend fun update(row: HarvestFillingEntity)

    /** Cascade from a deleted batch (HQ-12): every live row gets the parent's [at]. */
    @Query(
        "UPDATE harvest_filling SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE batchId = :batchId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfBatch(batchId: UUID, at: Instant, by: UUID)
}
