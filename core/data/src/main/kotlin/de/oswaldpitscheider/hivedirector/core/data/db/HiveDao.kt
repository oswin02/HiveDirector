package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface HiveDao {
    @Query("SELECT * FROM hive WHERE deletedAt IS NULL ORDER BY number COLLATE NOCASE")
    fun observeLive(): Flow<List<HiveEntity>>

    @Query("SELECT * FROM hive WHERE id = :id AND deletedAt IS NULL")
    fun observeLive(id: UUID): Flow<HiveEntity?>

    @Query("SELECT * FROM hive WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): HiveEntity?

    /** Live or deleted. */
    @Query("SELECT EXISTS(SELECT 1 FROM hive WHERE id = :id)")
    suspend fun exists(id: UUID): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM hive WHERE id = :id AND deletedAt IS NOT NULL)")
    suspend fun isDeleted(id: UUID): Boolean

    @Query("SELECT * FROM hive WHERE deletedAt IS NULL")
    suspend fun findAllLive(): List<HiveEntity>

    @Query("SELECT * FROM hive WHERE apiaryId = :apiaryId AND deletedAt IS NULL")
    suspend fun findLiveByApiary(apiaryId: UUID): List<HiveEntity>

    /** True when a live placement without `toDate` puts a colony into the hive. */
    @Query("SELECT EXISTS(SELECT 1 FROM colony_placement WHERE hiveId = :hiveId AND toDate IS NULL AND " + VISIBLE_CHILD_OF_COLONY + ")")
    suspend fun hasOpenPlacement(hiveId: UUID): Boolean

    @Insert
    suspend fun insert(hive: HiveEntity)

    @Update
    suspend fun update(hive: HiveEntity)
}
