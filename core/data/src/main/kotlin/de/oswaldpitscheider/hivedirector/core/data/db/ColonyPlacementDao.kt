package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

@Dao
interface ColonyPlacementDao {
    /** Newest first; on a move day the open (new) placement comes before the closed one. */
    @Query(
        "SELECT * FROM colony_placement WHERE colonyId = :colonyId AND " + VISIBLE_CHILD_OF_COLONY + " " +
            "ORDER BY fromDate DESC, toDate IS NULL DESC, toDate DESC",
    )
    fun observeLiveOfColony(colonyId: UUID): Flow<List<ColonyPlacementEntity>>

    @Query(
        "SELECT * FROM colony_placement WHERE hiveId = :hiveId AND " + VISIBLE_CHILD_OF_COLONY + " " +
            "ORDER BY fromDate DESC, toDate IS NULL DESC, toDate DESC",
    )
    fun observeLiveOfHive(hiveId: UUID): Flow<List<ColonyPlacementEntity>>

    @Query("SELECT * FROM colony_placement WHERE " + VISIBLE_CHILD_OF_COLONY)
    fun observeAllLive(): Flow<List<ColonyPlacementEntity>>

    @Query("SELECT * FROM colony_placement WHERE toDate IS NULL AND " + VISIBLE_CHILD_OF_COLONY)
    fun observeLiveOpen(): Flow<List<ColonyPlacementEntity>>

    @Query("SELECT * FROM colony_placement WHERE colonyId = :colonyId AND toDate IS NULL AND " + VISIBLE_CHILD_OF_COLONY)
    suspend fun findOpenOfColony(colonyId: UUID): List<ColonyPlacementEntity>

    @Query("SELECT * FROM colony_placement WHERE hiveId = :hiveId AND " + VISIBLE_CHILD_OF_COLONY)
    suspend fun findLiveOfHive(hiveId: UUID): List<ColonyPlacementEntity>

    @Query("SELECT * FROM colony_placement WHERE colonyId = :colonyId AND " + VISIBLE_CHILD_OF_COLONY)
    suspend fun findLiveOfColony(colonyId: UUID): List<ColonyPlacementEntity>

    @Insert
    suspend fun insert(placement: ColonyPlacementEntity)

    @Update
    suspend fun update(placement: ColonyPlacementEntity)

    /** Cascade from a deleted colony (HM-25): every live placement gets the colony's [at]. */
    @Query(
        "UPDATE colony_placement SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
