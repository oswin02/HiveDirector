package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** CB-02: combs and boxes given and taken at the colonies. */
@Dao
interface CombChangeDao {
    @Query("SELECT * FROM comb_change WHERE colonyId = :colonyId AND " + VISIBLE_COMB_CHANGE + " ORDER BY date DESC, updatedAt DESC")
    fun observeOfColony(colonyId: UUID): Flow<List<CombChangeEntity>>

    @Query("SELECT * FROM comb_change WHERE id = :id AND " + VISIBLE_COMB_CHANGE)
    fun observeLive(id: UUID): Flow<CombChangeEntity?>

    @Query("SELECT * FROM comb_change WHERE id = :id AND " + VISIBLE_COMB_CHANGE)
    suspend fun findLive(id: UUID): CombChangeEntity?

    @Insert
    suspend fun insert(change: CombChangeEntity)

    @Update
    suspend fun update(change: CombChangeEntity)

    /** CB-05, HM-25: deletes the colony's live records with the colony's [at]. */
    @Query(
        "UPDATE comb_change SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
