package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** BT-06: the yearly breeding assessments of the colonies. */
@Dao
interface BreedingAssessmentDao {
    @Query("SELECT * FROM breeding_assessment WHERE deletedAt IS NULL ORDER BY year DESC")
    fun observeLive(): Flow<List<BreedingAssessmentEntity>>

    @Query("SELECT * FROM breeding_assessment WHERE id = :id AND deletedAt IS NULL")
    fun observeLive(id: UUID): Flow<BreedingAssessmentEntity?>

    @Query("SELECT * FROM breeding_assessment WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): BreedingAssessmentEntity?

    /** Live or deleted: the id of an assessment comes from colony and year, so a deleted one is revived (BT-06). */
    @Query("SELECT * FROM breeding_assessment WHERE id = :id")
    suspend fun find(id: UUID): BreedingAssessmentEntity?

    @Insert
    suspend fun insert(row: BreedingAssessmentEntity)

    @Update
    suspend fun update(row: BreedingAssessmentEntity)

    /** HM-25: deletes the colony's live assessments with the colony's [at]. */
    @Query(
        "UPDATE breeding_assessment SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
