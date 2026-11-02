package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface HiveDao {
    @Query("SELECT hive.*, " + CURRENT_APIARY + " FROM hive WHERE deletedAt IS NULL ORDER BY number COLLATE NOCASE")
    fun observeLive(): Flow<List<HiveWithApiary>>

    @Query("SELECT hive.*, " + CURRENT_APIARY + " FROM hive WHERE id = :id AND deletedAt IS NULL")
    fun observeLive(id: UUID): Flow<HiveWithApiary?>

    @Query("SELECT * FROM hive WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): HiveEntity?

    /** Live or deleted. */
    @Query("SELECT EXISTS(SELECT 1 FROM hive WHERE id = :id)")
    suspend fun exists(id: UUID): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM hive WHERE id = :id AND deletedAt IS NOT NULL)")
    suspend fun isDeleted(id: UUID): Boolean

    @Query("SELECT * FROM hive WHERE deletedAt IS NULL")
    suspend fun findAllLive(): List<HiveEntity>

    /** True when a live placement without `toDate` puts a colony into the hive. */
    @Query("SELECT EXISTS(SELECT 1 FROM colony_placement WHERE hiveId = :hiveId AND toDate IS NULL AND " + VISIBLE_CHILD_OF_COLONY + ")")
    suspend fun hasOpenPlacement(hiveId: UUID): Boolean

    @Insert
    suspend fun insert(hive: HiveEntity)

    @Update
    suspend fun update(hive: HiveEntity)
}

/** WA-11: the apiary of the hive's open stay, as the column `currentApiaryId`. */
const val CURRENT_APIARY = "(SELECT s.apiaryId FROM hive_stay s WHERE s.hiveId = hive.id AND s.toDate IS NULL AND s.deletedAt IS NULL ORDER BY s.fromDate DESC LIMIT 1) AS currentApiaryId"
