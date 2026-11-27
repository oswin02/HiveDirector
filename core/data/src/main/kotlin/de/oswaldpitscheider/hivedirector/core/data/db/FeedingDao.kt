package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** FD-04: feed given to the colonies. */
@Dao
interface FeedingDao {
    @Query("SELECT * FROM feeding WHERE colonyId = :colonyId AND " + VISIBLE_FEEDING + " ORDER BY date DESC, updatedAt DESC")
    fun observeOfColony(colonyId: UUID): Flow<List<FeedingEntity>>

    @Query("SELECT * FROM feeding WHERE id = :id AND " + VISIBLE_FEEDING)
    fun observeLive(id: UUID): Flow<FeedingEntity?>

    @Query("SELECT * FROM feeding WHERE id = :id AND " + VISIBLE_FEEDING)
    suspend fun findLive(id: UUID): FeedingEntity?

    @Insert
    suspend fun insert(feeding: FeedingEntity)

    @Update
    suspend fun update(feeding: FeedingEntity)

    /** FD-07, HM-25: deletes the colony's live feedings with the colony's [at]. */
    @Query(
        "UPDATE feeding SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
