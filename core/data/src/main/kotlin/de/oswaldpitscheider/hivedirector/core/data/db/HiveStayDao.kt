package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** Stays of live hives (WA-11); a stay of a deleted hive arriving by sync stays hidden (SY-15). */
@Dao
interface HiveStayDao {
    @Query("SELECT * FROM hive_stay WHERE " + VISIBLE_STAY)
    fun observeLive(): Flow<List<HiveStayEntity>>

    @Query("SELECT * FROM hive_stay WHERE hiveId = :hiveId AND " + VISIBLE_STAY + " ORDER BY fromDate DESC, (toDate IS NULL) DESC, toDate DESC")
    fun observeOfHive(hiveId: UUID): Flow<List<HiveStayEntity>>

    @Query("SELECT * FROM hive_stay WHERE " + VISIBLE_STAY)
    suspend fun findLive(): List<HiveStayEntity>

    @Query("SELECT * FROM hive_stay WHERE apiaryId = :apiaryId AND toDate IS NULL AND " + VISIBLE_STAY)
    suspend fun findOpenAt(apiaryId: UUID): List<HiveStayEntity>

    @Insert
    suspend fun insert(stay: HiveStayEntity)

    @Update
    suspend fun update(stay: HiveStayEntity)

    /** Cascade from a deleted hive: every live stay gets the parent's [at]. */
    @Query(
        "UPDATE hive_stay SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE hiveId = :hiveId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfHive(hiveId: UUID, at: Instant, by: UUID)
}
