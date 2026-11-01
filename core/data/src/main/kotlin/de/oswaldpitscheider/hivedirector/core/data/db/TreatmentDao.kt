package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

@Dao
interface TreatmentDao {
    @Query("SELECT * FROM treatment WHERE " + VISIBLE_CHILD_OF_COLONY + " ORDER BY date DESC")
    fun observeLive(): Flow<List<TreatmentEntity>>

    @Query("SELECT * FROM treatment WHERE colonyId = :colonyId AND " + VISIBLE_CHILD_OF_COLONY + " ORDER BY date DESC, updatedAt DESC")
    fun observeLiveOfColony(colonyId: UUID): Flow<List<TreatmentEntity>>

    @Query("SELECT * FROM treatment WHERE id = :id AND " + VISIBLE_CHILD_OF_COLONY)
    fun observeLive(id: UUID): Flow<TreatmentEntity?>

    @Query("SELECT * FROM treatment WHERE id = :id AND " + VISIBLE_CHILD_OF_COLONY)
    suspend fun findLive(id: UUID): TreatmentEntity?

    @Insert
    suspend fun insert(treatment: TreatmentEntity)

    @Update
    suspend fun update(treatment: TreatmentEntity)

    /** Cascade from a deleted colony (HM-25): every live row gets the parent's [at]. */
    @Query(
        "UPDATE treatment SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
