package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.MapColumn
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface OwnHiveTypeDao {
    @Query("SELECT * FROM own_hive_type WHERE deletedAt IS NULL")
    fun observeLive(): Flow<List<OwnHiveTypeEntity>>

    @Query("SELECT * FROM own_hive_type WHERE deletedAt IS NULL")
    suspend fun findAllLive(): List<OwnHiveTypeEntity>

    @Query("SELECT * FROM own_hive_type WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): OwnHiveTypeEntity?

    /** HT-06: how many live hives have each own type. */
    @Query("SELECT ownTypeId, COUNT(*) AS hives FROM hive WHERE deletedAt IS NULL AND ownTypeId IS NOT NULL GROUP BY ownTypeId")
    fun observeUsage(): Flow<Map<@MapColumn("ownTypeId") UUID, @MapColumn("hives") Int>>

    @Query("SELECT EXISTS(SELECT 1 FROM hive WHERE deletedAt IS NULL AND ownTypeId = :id)")
    suspend fun isInUse(id: UUID): Boolean

    @Insert
    suspend fun insert(type: OwnHiveTypeEntity)

    @Update
    suspend fun update(type: OwnHiveTypeEntity)
}
