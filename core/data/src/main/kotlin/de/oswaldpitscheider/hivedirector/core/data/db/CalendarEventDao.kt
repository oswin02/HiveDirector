package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** CA-01: the events of the operation. */
@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_event WHERE " + VISIBLE_CALENDAR_EVENT + " ORDER BY startDate, startTime, title")
    fun observeAll(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_event WHERE id = :id AND " + VISIBLE_CALENDAR_EVENT)
    fun observeLive(id: UUID): Flow<CalendarEventEntity?>

    @Query("SELECT * FROM calendar_event WHERE id = :id AND " + VISIBLE_CALENDAR_EVENT)
    suspend fun findLive(id: UUID): CalendarEventEntity?

    @Insert
    suspend fun insert(event: CalendarEventEntity)

    @Update
    suspend fun update(event: CalendarEventEntity)

    /** CA-03, HM-25: deletes the colony's live events with the colony's [at]. */
    @Query(
        "UPDATE calendar_event SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE colonyId = :colonyId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveOfColony(colonyId: UUID, at: Instant, by: UUID)
}
