package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminder WHERE doneAt IS NULL AND " + VISIBLE_REMINDER + " ORDER BY dueDate, title COLLATE NOCASE")
    fun observeOpen(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminder WHERE doneAt IS NOT NULL AND " + VISIBLE_REMINDER + " ORDER BY doneAt DESC")
    fun observeDone(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminder WHERE id = :id AND " + VISIBLE_REMINDER)
    fun observeLive(id: UUID): Flow<ReminderEntity?>

    @Query("SELECT * FROM reminder WHERE id = :id AND " + VISIBLE_REMINDER)
    suspend fun findLive(id: UUID): ReminderEntity?

    @Insert
    suspend fun insert(reminder: ReminderEntity)

    @Update
    suspend fun update(reminder: ReminderEntity)

    /** Cascade from a deleted colony (HM-25): every live row gets the parent's [at]. */
    @Query(
        "UPDATE reminder SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
