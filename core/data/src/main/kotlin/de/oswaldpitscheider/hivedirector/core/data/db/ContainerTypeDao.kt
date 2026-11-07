package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.MapColumn
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** HV-28: the container types. */
@Dao
interface ContainerTypeDao {
    @Query("SELECT * FROM container_type WHERE deletedAt IS NULL")
    fun observeLive(): Flow<List<ContainerTypeEntity>>

    @Query("SELECT * FROM container_type WHERE deletedAt IS NULL")
    suspend fun findAllLive(): List<ContainerTypeEntity>

    @Query("SELECT * FROM container_type WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): ContainerTypeEntity?

    /** HV-28: how many live containers have each type. */
    @Query("SELECT typeId, COUNT(*) AS containers FROM harvest_container WHERE deletedAt IS NULL AND typeId IS NOT NULL GROUP BY typeId")
    fun observeUsage(): Flow<Map<@MapColumn("typeId") UUID, @MapColumn("containers") Int>>

    @Query("SELECT EXISTS(SELECT 1 FROM harvest_container WHERE deletedAt IS NULL AND typeId = :id)")
    suspend fun isInUse(id: UUID): Boolean

    @Insert
    suspend fun insert(type: ContainerTypeEntity)

    @Update
    suspend fun update(type: ContainerTypeEntity)
}
