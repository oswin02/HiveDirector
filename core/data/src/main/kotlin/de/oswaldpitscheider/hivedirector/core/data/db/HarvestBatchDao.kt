package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface HarvestBatchDao {
    @Query("SELECT * FROM harvest_batch WHERE deletedAt IS NULL ORDER BY date DESC, code COLLATE NOCASE")
    fun observeLive(): Flow<List<HarvestBatchEntity>>

    @Query("SELECT * FROM harvest_batch WHERE id = :id AND deletedAt IS NULL")
    fun observeLive(id: UUID): Flow<HarvestBatchEntity?>

    @Query("SELECT * FROM harvest_batch WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): HarvestBatchEntity?

    @Query("SELECT * FROM harvest_batch WHERE deletedAt IS NULL")
    suspend fun findAllLive(): List<HarvestBatchEntity>

    @Insert
    suspend fun insert(batch: HarvestBatchEntity)

    @Update
    suspend fun update(batch: HarvestBatchEntity)
}
