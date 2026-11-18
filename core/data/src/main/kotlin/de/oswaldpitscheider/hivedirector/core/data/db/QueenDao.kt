package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** QN-01 to QN-16: queens and their assignments to colonies. */
@Dao
interface QueenDao {
    @Query("SELECT * FROM queen WHERE deletedAt IS NULL")
    fun observeLive(): Flow<List<QueenEntity>>

    @Query("SELECT * FROM queen WHERE id = :id AND deletedAt IS NULL")
    fun observeLive(id: UUID): Flow<QueenEntity?>

    @Query("SELECT * FROM queen WHERE deletedAt IS NULL")
    suspend fun findAllLive(): List<QueenEntity>

    @Query("SELECT * FROM queen WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLive(id: UUID): QueenEntity?

    @Insert
    suspend fun insert(queen: QueenEntity)

    @Update
    suspend fun update(queen: QueenEntity)

    @Query("SELECT * FROM queen_assignment WHERE deletedAt IS NULL")
    fun observeLiveAssignments(): Flow<List<QueenAssignmentEntity>>

    @Query("SELECT * FROM queen_assignment WHERE deletedAt IS NULL AND toDate IS NULL AND (colonyId = :colonyId OR queenId = :queenId)")
    suspend fun findOpenAssignments(colonyId: UUID, queenId: UUID?): List<QueenAssignmentEntity>

    @Insert
    suspend fun insertAssignment(assignment: QueenAssignmentEntity)

    @Update
    suspend fun updateAssignment(assignment: QueenAssignmentEntity)

    /** Deletes the queen's live assignments with the queen's [at] (the cascade of a deleted queen). */
    @Query(
        "UPDATE queen_assignment SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE queenId = :queenId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveAssignmentsOfQueen(queenId: UUID, at: Instant, by: UUID)

    /** HM-25: deletes the colony's live assignments with the colony's [at]. */
    @Query(
        "UPDATE queen_assignment SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveAssignmentsOfColony(colonyId: UUID, at: Instant, by: UUID)
}
