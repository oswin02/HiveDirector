package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface HarvestContainerDao {
    @Query("SELECT * FROM harvest_container WHERE deletedAt IS NULL")
    fun observeLive(): Flow<List<HarvestContainerEntity>>

    @Query("SELECT * FROM harvest_container WHERE deletedAt IS NULL")
    suspend fun findAllLive(): List<HarvestContainerEntity>

    @Query("SELECT * FROM harvest_container WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): HarvestContainerEntity?

    /** QR-47: true when a container with this UUID existed and was deleted. */
    @Query("SELECT EXISTS(SELECT 1 FROM harvest_container WHERE id = :id AND deletedAt IS NOT NULL)")
    suspend fun isDeleted(id: UUID): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM harvest_container WHERE id = :id)")
    suspend fun exists(id: UUID): Boolean

    @Insert
    suspend fun insert(container: HarvestContainerEntity)

    @Update
    suspend fun update(container: HarvestContainerEntity)
}
