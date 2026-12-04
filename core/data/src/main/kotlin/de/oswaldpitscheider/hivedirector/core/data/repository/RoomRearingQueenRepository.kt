package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingQueens
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingQueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** RS-17, RS-18, RS-30, RS-32: makes the queens of a rearing series, each write in one transaction. */
class RoomRearingQueenRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : RearingQueenRepository {
    private val rearing = db.rearingDao()
    private val queens = db.queenDao()
    private val assigning by lazy { RoomQueenRepository(db, clock, ids, devices, zones) }

    override suspend fun create(seriesId: UUID, count: Int): WriteResult<List<Queen>> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val series = findSeries(seriesId) ?: return@withTransaction WriteResult.NotFound
            make(series, count, stamp, today, notes = null)
        }
    }

    override suspend fun createForNuc(cellId: UUID, notes: String): WriteResult<Queen> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val row = rearing.findCellLive(cellId) ?: return@withTransaction WriteResult.NotFound
            val cell = row.toDomain()
            val series = findSeries(cell.seriesId) ?: return@withTransaction WriteResult.NotFound
            if (cell.outcome != RearingOutcome.LAYING) return@withTransaction rejected(ValidationError.REARING_NUC_NOT_LAYING)
            if (cell.queenId?.let { queens.findLive(it) } != null) return@withTransaction rejected(ValidationError.REARING_NUC_HAS_QUEEN)
            make(series, 1, stamp, today, notes).single { queen ->
                rearing.updateCell(cell.copy(meta = stamp.touch(cell.meta), queenId = queen.meta.id).toEntity(row.meta.syncedVersion))
            }
        }
    }

    override suspend fun createForColony(colonyId: UUID): WriteResult<Queen> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val colony = db.colonyDao().findLive(colonyId)?.toDomain() ?: return@withTransaction WriteResult.NotFound
            val formation = db.colonyFormationDao().findOfColony(colonyId).map { it.toDomain() }.firstOrNull { it.rearingSeriesId != null }
                ?: return@withTransaction WriteResult.NotFound
            val series = formation.rearingSeriesId?.let { findSeries(it) } ?: return@withTransaction WriteResult.NotFound
            if (colony.status != ColonyStatus.ACTIVE) return@withTransaction rejected(ValidationError.COLONY_NOT_ACTIVE)
            val open = queens.findOpenAssignments(colonyId, null).map { it.toDomain() }
            if (Queens.current(colonyId, open) != null) return@withTransaction rejected(ValidationError.REARING_COLONY_HAS_QUEEN)
            make(series, 1, stamp, today, notes = null).single { queen ->
                // The colony has no queen and the day is not ahead, so the assignment cannot be rejected.
                val placing = QueenPlacing(colonyId, RearingQueens.assignedFrom(series, formation.date, today))
                check(assigning.assign(queen.meta.id, placing) is WriteResult.Saved)
            }
        }
    }

    private suspend fun findSeries(id: UUID): RearingSeries? = rearing.findSeriesLive(id)?.toDomain()

    private fun rejected(error: ValidationError) = WriteResult.Rejected(setOf(error))

    /** RS-17: checks the number and the queen, then saves [count] of them; called inside a transaction. */
    private suspend fun make(series: RearingSeries, count: Int, stamp: RecordStamp, today: LocalDate, notes: String?): WriteResult<List<Queen>> {
        RearingQueens.check(series, count, queens.findAllLive().map { it.toDomain() })?.let { return rejected(it) }
        val checked = List(count) { RearingQueens.build(series, stamp.newMeta(ids), today, notes) }
        checked.filterIsInstance<Validated.Invalid>().firstOrNull()?.let { return WriteResult.Rejected(it.errors) }
        val made = checked.map { (it as Validated.Valid).value }
        for (queen in made) queens.insert(queen.toEntity(syncedVersion = null))
        return WriteResult.Saved(made)
    }

    /** The one queen of a successful write, after [then] has linked her. */
    private suspend fun WriteResult<List<Queen>>.single(then: suspend (Queen) -> Unit): WriteResult<Queen> = when (this) {
        is WriteResult.Saved -> {
            val queen = value.single()
            then(queen)
            WriteResult.Saved(queen)
        }
        is WriteResult.Rejected -> this
        WriteResult.NotFound -> WriteResult.NotFound
    }
}
