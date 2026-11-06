package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

@Dao
interface HarvestExtractionDao {
    @Query("SELECT * FROM harvest_extraction WHERE batchId = :batchId AND " + VISIBLE_HARVEST_EXTRACTION + " ORDER BY date DESC, rowid DESC")
    fun observeLiveOfBatch(batchId: UUID): Flow<List<HarvestExtractionEntity>>

    @Query("SELECT * FROM harvest_extraction WHERE " + VISIBLE_HARVEST_EXTRACTION + " ORDER BY date DESC, rowid DESC")
    fun observeAllLive(): Flow<List<HarvestExtractionEntity>>

    @Query("SELECT * FROM harvest_extraction WHERE id = :id AND " + VISIBLE_HARVEST_EXTRACTION)
    suspend fun findLive(id: UUID): HarvestExtractionEntity?

    @Query("SELECT id FROM harvest_extraction WHERE " + VISIBLE_HARVEST_EXTRACTION)
    suspend fun liveIds(): List<UUID>

    @Insert
    suspend fun insert(extraction: HarvestExtractionEntity)

    @Update
    suspend fun update(extraction: HarvestExtractionEntity)

    /** Cascade from a deleted batch (HV-24): every live row gets the parent's [at]. */
    @Query(
        "UPDATE harvest_extraction SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE batchId = :batchId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfBatch(batchId: UUID, at: Instant, by: UUID)
}
