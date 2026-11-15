package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** HQ-09: the liquefactions of the batches. */
@Dao
interface HarvestLiquefactionDao {
    @Query("SELECT * FROM harvest_liquefaction WHERE batchId = :batchId AND " + VISIBLE_HARVEST_LIQUEFACTION + " ORDER BY date DESC, rowid DESC")
    fun observeLiveOfBatch(batchId: UUID): Flow<List<HarvestLiquefactionEntity>>

    @Query("SELECT * FROM harvest_liquefaction WHERE " + VISIBLE_HARVEST_LIQUEFACTION + " ORDER BY date DESC, rowid DESC")
    fun observeAllLive(): Flow<List<HarvestLiquefactionEntity>>

    @Query("SELECT * FROM harvest_liquefaction WHERE id = :id AND " + VISIBLE_HARVEST_LIQUEFACTION)
    suspend fun findLive(id: UUID): HarvestLiquefactionEntity?

    @Query("SELECT * FROM harvest_liquefaction")
    suspend fun all(): List<HarvestLiquefactionEntity>

    @Insert
    suspend fun insert(row: HarvestLiquefactionEntity)

    @Update
    suspend fun update(row: HarvestLiquefactionEntity)

    /** Cascade from a deleted batch (HQ-12): every live row gets the parent's [at]. */
    @Query(
        "UPDATE harvest_liquefaction SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE batchId = :batchId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfBatch(batchId: UUID, at: Instant, by: UUID)
}
