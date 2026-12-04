package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.QueenAssignmentEntity
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.AssignPlan
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class RoomQueenRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : QueenRepository {
    private val queens = db.queenDao()

    override fun observeAll(): Flow<List<Queen>> = queens.observeLive().map { rows ->
        rows.map { it.toDomain() }.sortedWith(
            compareBy<Queen> { it.status != QueenStatus.ACTIVE }.thenByDescending { it.year ?: Int.MIN_VALUE }.thenBy { it.studbookNumber },
        )
    }

    override fun observe(id: UUID): Flow<Queen?> = queens.observeLive(id).map { it?.toDomain() }

    override fun observeAssignments(): Flow<List<QueenAssignment>> = queens.observeLiveAssignments().map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(input: QueenInput, assignTo: QueenPlacing?): WriteResult<Queen> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val queen = when (val checked = check(input, stamp.newMeta(ids), today)) {
                is Validated.Invalid -> return@withTransaction WriteResult.Rejected(checked.errors)
                is Validated.Valid -> checked.value
            }
            // The assignment is checked before anything is written, so a rejected one keeps no queen either.
            val open = assignTo?.let { openRows(it.colonyId, queen.meta.id) }
            if (assignTo != null) {
                db.colonyDao().findLive(assignTo.colonyId) ?: return@withTransaction WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND))
                val plan = Queens.assign(queen.meta.id, assignTo.colonyId, assignTo.from, today, open.orEmpty().map { it.toDomain() })
                if (plan is AssignPlan.Rejected) return@withTransaction WriteResult.Rejected(plan.errors)
            }
            queens.insert(queen.toEntity(syncedVersion = null))
            if (assignTo != null) assignChecked(queen.meta.id, assignTo, stamp, today)
            WriteResult.Saved(queen)
        }
    }

    override suspend fun update(id: UUID, input: QueenInput): WriteResult<Queen> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val row = queens.findLive(id) ?: return@withTransaction WriteResult.NotFound
            // RS-19: a queen made from a series keeps it.
            check(input, stamp.touch(row.meta.toDomain()), today).keeping { it.copy(rearingSeriesId = row.rearingSeriesId) }
                .saveWith { queens.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = queens.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val queen = row.toDomain()
            queens.update(queen.copy(meta = stamp.delete(queen.meta)).toEntity(row.meta.syncedVersion))
            queens.deleteLiveAssignmentsOfQueen(id, stamp.at, stamp.by)
            // The papers first: they are found through the results, which the next line deletes.
            db.attachmentDao().deleteLiveOfQueenResults(id, stamp.at, stamp.by)
            db.koerungResultDao().deleteLiveOfQueen(id, stamp.at, stamp.by)
            WriteResult.Saved(Unit)
        }
    }

    override suspend fun assign(queenId: UUID, placing: QueenPlacing): WriteResult<QueenAssignment> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            queens.findLive(queenId) ?: return@withTransaction WriteResult.NotFound
            assignChecked(queenId, placing, stamp, today)
        }
    }

    override suspend fun end(colonyId: UUID, on: LocalDate, status: QueenStatus?): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val rows = openRows(colonyId, queenId = null)
            val current = Queens.current(colonyId, rows.map { it.toDomain() })
                ?: return@withTransaction WriteResult.Rejected(setOf(ValidationError.QUEEN_NOT_ASSIGNED))
            val errors = buildSet {
                if (on > today) add(ValidationError.DATE_IN_FUTURE)
                if (rows.any { it.fromDate > on }) add(ValidationError.END_BEFORE_START)
            }
            if (errors.isNotEmpty()) return@withTransaction WriteResult.Rejected(errors)
            rows.forEach { close(it, on, stamp) }
            if (status != null) setStatus(current.queenId, status, on, stamp)
            WriteResult.Saved(Unit)
        }
    }

    /** QN-04, QN-05: the rules that need the other queens, on top of the input's own checks. */
    private suspend fun check(input: QueenInput, meta: RecordMeta, today: LocalDate): Validated<Queen> {
        val all = queens.findAllLive().map { it.toDomain() }
        val errors = buildSet {
            if (Queens.withSameNumber(all, input.studbookNumber, except = meta.id) != null) add(ValidationError.QUEEN_NUMBER_TAKEN)
            val mother = input.motherId
            if (mother != null && mother != meta.id && !Queens.isAllowedMother(meta.id, mother, all)) {
                add(ValidationError.QUEEN_MOTHER_CYCLE)
            }
        }
        return when (val own = input.toEntity(meta, today)) {
            is Validated.Invalid -> Validated.Invalid(own.errors + errors)
            is Validated.Valid -> if (errors.isEmpty()) own else Validated.Invalid(errors)
        }
    }

    /** QN-10, QN-12, QN-13: closes the open assignments of the colony and of the queen and opens the new one. */
    private suspend fun assignChecked(queenId: UUID, placing: QueenPlacing, stamp: RecordStamp, today: LocalDate): WriteResult<QueenAssignment> {
        db.colonyDao().findLive(placing.colonyId) ?: return WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND))
        val rows = openRows(placing.colonyId, queenId)
        val open = rows.map { it.toDomain() }
        val previous = Queens.current(placing.colonyId, open)
        return when (val plan = Queens.assign(queenId, placing.colonyId, placing.from, today, open)) {
            is AssignPlan.Rejected -> WriteResult.Rejected(plan.errors)
            is AssignPlan.Ok -> {
                val closing = plan.closing.map { it.meta.id }.toSet()
                rows.filter { it.meta.id in closing }.forEach { close(it, placing.from, stamp) }
                val status = placing.previousStatus
                if (status != null && previous != null && previous.queenId != queenId) setStatus(previous.queenId, status, placing.from, stamp)
                val assignment = QueenAssignment(stamp.newMeta(ids), placing.colonyId, queenId, placing.from)
                queens.insertAssignment(assignment.toEntity(syncedVersion = null))
                WriteResult.Saved(assignment)
            }
        }
    }

    /** The open assignments of the colony and, with [queenId], of the queen. */
    private suspend fun openRows(colonyId: UUID, queenId: UUID?): List<QueenAssignmentEntity> = queens.findOpenAssignments(colonyId, queenId)

    private suspend fun close(row: QueenAssignmentEntity, on: LocalDate, stamp: RecordStamp) {
        val current = row.toDomain()
        queens.updateAssignment(current.copy(meta = stamp.touch(current.meta), to = on).toEntity(row.meta.syncedVersion))
    }

    private suspend fun setStatus(queenId: UUID, status: QueenStatus, on: LocalDate, stamp: RecordStamp) {
        val row = queens.findLive(queenId) ?: return
        val queen = row.toDomain()
        queens.update(queen.copy(meta = stamp.touch(queen.meta), status = status, statusDate = on).toEntity(row.meta.syncedVersion))
    }
}
