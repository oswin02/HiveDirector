package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** CF-09: how the colonies were formed. */
@Dao
interface ColonyFormationDao {
    @Query("SELECT * FROM colony_formation WHERE " + VISIBLE_COLONY_FORMATION + " ORDER BY date DESC, updatedAt DESC")
    fun observeLive(): Flow<List<ColonyFormationEntity>>

    @Query("SELECT * FROM colony_formation WHERE id = :id AND " + VISIBLE_COLONY_FORMATION)
    fun observeLive(id: UUID): Flow<ColonyFormationEntity?>

    @Query("SELECT * FROM colony_formation WHERE colonyId = :colonyId AND " + VISIBLE_COLONY_FORMATION + " ORDER BY date DESC, updatedAt DESC")
    fun observeOfColony(colonyId: UUID): Flow<List<ColonyFormationEntity>>

    /** RS-32: the same rows once, for the rules of a write. */
    @Query("SELECT * FROM colony_formation WHERE colonyId = :colonyId AND " + VISIBLE_COLONY_FORMATION + " ORDER BY date DESC, updatedAt DESC")
    suspend fun findOfColony(colonyId: UUID): List<ColonyFormationEntity>

    @Query("SELECT * FROM colony_formation WHERE id = :id AND " + VISIBLE_COLONY_FORMATION)
    suspend fun findLive(id: UUID): ColonyFormationEntity?

    @Insert
    suspend fun insert(formation: ColonyFormationEntity)

    @Update
    suspend fun update(formation: ColonyFormationEntity)

    /** HM-25, CF-11: deletes the colony's live formations with the colony's [at]. */
    @Query(
        "UPDATE colony_formation SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
