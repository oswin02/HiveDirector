package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID

/** RS-01, RS-14: the rearing series and their mating nucs (ADR 0112). */
@Dao
interface RearingDao {
    @Query("SELECT * FROM rearing_series WHERE deletedAt IS NULL ORDER BY graftDate DESC, name COLLATE NOCASE")
    fun observeSeries(): Flow<List<RearingSeriesEntity>>

    @Query("SELECT * FROM rearing_series WHERE id = :id AND deletedAt IS NULL")
    fun observeSeriesLive(id: UUID): Flow<RearingSeriesEntity?>

    @Query("SELECT * FROM rearing_series WHERE id = :id AND deletedAt IS NULL")
    suspend fun findSeriesLive(id: UUID): RearingSeriesEntity?

    @Insert
    suspend fun insertSeries(series: RearingSeriesEntity)

    @Update
    suspend fun updateSeries(series: RearingSeriesEntity)

    @Query("SELECT * FROM rearing_cell WHERE seriesId = :seriesId AND " + VISIBLE_REARING_CELL + " ORDER BY rowid")
    fun observeCells(seriesId: UUID): Flow<List<RearingCellEntity>>

    /** RS-14: the same rows once, for the rules of a write. */
    @Query("SELECT * FROM rearing_cell WHERE seriesId = :seriesId AND " + VISIBLE_REARING_CELL + " ORDER BY rowid")
    suspend fun findCells(seriesId: UUID): List<RearingCellEntity>

    @Query("SELECT * FROM rearing_cell WHERE " + VISIBLE_REARING_CELL + " ORDER BY rowid")
    fun observeAllCells(): Flow<List<RearingCellEntity>>

    @Query("SELECT * FROM rearing_cell WHERE id = :id AND " + VISIBLE_REARING_CELL)
    suspend fun findCellLive(id: UUID): RearingCellEntity?

    @Insert
    suspend fun insertCell(cell: RearingCellEntity)

    @Update
    suspend fun updateCell(cell: RearingCellEntity)

    /** RS-08: deletes the live mating nucs of a series with the series' [at]. */
    @Query(
        "UPDATE rearing_cell SET version = version + 1, updatedAt = :at, updatedBy = :by, deletedAt = :at " +
            "WHERE seriesId = :seriesId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveCellsOfSeries(seriesId: UUID, at: Instant, by: UUID)

    /** RS-07, RS-08: every live task of a series that is not done, also one whose colony is deleted. */
    @Query("SELECT * FROM task WHERE rearingSeriesId = :seriesId AND deletedAt IS NULL AND doneAt IS NULL")
    suspend fun findOpenTasks(seriesId: UUID): List<TaskEntity>

    /** RS-28: every live task of a series, done ones too. */
    @Query("SELECT * FROM task WHERE rearingSeriesId = :seriesId AND deletedAt IS NULL")
    suspend fun findTasks(seriesId: UUID): List<TaskEntity>

    /** RS-28: the live series that name a mating station. */
    @Query("SELECT * FROM rearing_series WHERE matingStationId = :stationId AND deletedAt IS NULL")
    suspend fun findSeriesOfStation(stationId: UUID): List<RearingSeriesEntity>

    /** RS-04: the visible tasks of a series by due date. */
    @Query("SELECT * FROM task WHERE rearingSeriesId = :seriesId AND " + VISIBLE_TASK + " ORDER BY dueDate, title COLLATE NOCASE")
    fun observeTasks(seriesId: UUID): Flow<List<TaskEntity>>
}
