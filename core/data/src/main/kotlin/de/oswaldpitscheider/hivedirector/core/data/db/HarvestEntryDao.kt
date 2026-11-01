package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

@Dao
interface HarvestEntryDao {
    /** In the order they were added. Includes entries of deleted colonies (HV-09). */
    @Query("SELECT * FROM harvest_entry WHERE batchId = :batchId AND " + VISIBLE_HARVEST_ENTRY + " ORDER BY rowid")
    fun observeLiveOfBatch(batchId: UUID): Flow<List<HarvestEntryEntity>>

    @Query("SELECT * FROM harvest_entry WHERE " + VISIBLE_HARVEST_ENTRY + " ORDER BY rowid")
    fun observeAllLive(): Flow<List<HarvestEntryEntity>>

    @Query("SELECT * FROM harvest_entry WHERE colonyId = :colonyId AND " + VISIBLE_HARVEST_ENTRY + " ORDER BY rowid")
    fun observeLiveOfColony(colonyId: UUID): Flow<List<HarvestEntryEntity>>

    @Query("SELECT * FROM harvest_entry WHERE id = :id AND " + VISIBLE_HARVEST_ENTRY)
    suspend fun findLive(id: UUID): HarvestEntryEntity?

    @Insert
    suspend fun insert(entry: HarvestEntryEntity)

    @Update
    suspend fun update(entry: HarvestEntryEntity)

    /** Cascade from a deleted batch (HV-08): every live row gets the parent's [at]. */
    @Query(
        "UPDATE harvest_entry SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE batchId = :batchId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfBatch(batchId: UUID, at: Instant, by: UUID)
}
