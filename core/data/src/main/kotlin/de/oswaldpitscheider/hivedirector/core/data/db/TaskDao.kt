package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

@Dao
interface TaskDao {
    @Query("SELECT * FROM reminder WHERE doneAt IS NULL AND " + VISIBLE_TASK + " ORDER BY dueDate, title COLLATE NOCASE")
    fun observeOpen(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM reminder WHERE doneAt IS NOT NULL AND " + VISIBLE_TASK + " ORDER BY doneAt DESC")
    fun observeDone(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM reminder WHERE id = :id AND " + VISIBLE_TASK)
    fun observeLive(id: UUID): Flow<TaskEntity?>

    @Query("SELECT * FROM reminder WHERE id = :id AND " + VISIBLE_TASK)
    suspend fun findLive(id: UUID): TaskEntity?

    @Insert
    suspend fun insert(task: TaskEntity)

    @Update
    suspend fun update(task: TaskEntity)

    /** Cascade from a deleted colony (HM-25): every live row gets the parent's [at]. */
    @Query(
        "UPDATE reminder SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
