package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyFormations
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyMergeRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.FormationHive
import de.oswaldpitscheider.hivedirector.core.model.repository.FormedColony
import de.oswaldpitscheider.hivedirector.core.model.repository.MergeQueen
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyFormationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

/**
 * Makes a formation with everything it needs in one transaction (CF-07). The colony, the hive, the queen and the tasks are made
 * by the repositories that know their rules; when one of them rejects, [Rollback] ends the transaction and nothing stays. That is
 * the way an invalid form is reported, no error of the app, so it does not go to the error log.
 */
class RoomColonyFormationRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : ColonyFormationRepository {
    private val formations = db.colonyFormationDao()
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices, zones) }
    private val hives by lazy { RoomHiveRepository(db, clock, ids, devices, zones) }
    private val queens by lazy { RoomQueenRepository(db, clock, ids, devices, zones) }
    private val tasks by lazy { RoomTaskRepository(db, clock, ids, devices) }

    private class Rollback(val errors: Set<ValidationError>) : RuntimeException()

    override fun observeAll(): Flow<List<ColonyFormation>> = formations.observeLive().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<ColonyFormation?> = formations.observeLive(id).map { it?.toDomain() }

    override fun observeOfColony(colonyId: UUID): Flow<List<ColonyFormation>> = formations.observeOfColony(colonyId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun form(request: ColonyFormationRequest): WriteResult<FormedColony> {
        val input = request.formation
        if (input.kind == FormationKind.MERGE) return WriteResult.Rejected(setOf(ValidationError.FORMATION_KIND_IS_MERGE))
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return try {
            db.withTransaction { make(request, stamp, today) }
        } catch (rollback: Rollback) {
            WriteResult.Rejected(rollback.errors)
        }
    }

    private suspend fun make(request: ColonyFormationRequest, stamp: RecordStamp, today: java.time.LocalDate): WriteResult<FormedColony> {
        val input = request.formation
        // The rules of the formation itself first, with a placeholder colony, so a plain input error costs no write.
        (input.toEntity(stamp.newMeta(ids), UUID(0, 0), today) as? Validated.Invalid)?.let { throw Rollback(it.errors) }
        input.motherColonyId?.let { if (db.colonyDao().findLive(it) == null) throw Rollback(setOf(ValidationError.COLONY_NOT_FOUND)) }
        // RS-32: the rearing series of a queen cell exists.
        val series = input.rearingSeriesId.takeIf { input.queenGiven == QueenGiven.CELL }
        series?.let { if (db.rearingDao().findSeriesLive(it) == null) throw Rollback(setOf(ValidationError.REARING_SERIES_MISSING)) }
        val hiveId = when (val hive = request.hive) {
            null -> null
            is FormationHive.Existing -> hive.hiveId
            is FormationHive.New -> hives.create(hive.input).saved().meta.id
        }
        val queenId = if (input.queenGiven == QueenGiven.QUEEN) {
            input.queenId
                ?: request.newQueen?.let { queens.create(it).saved().meta.id }
                ?: throw Rollback(setOf(ValidationError.FORMATION_QUEEN_MISSING))
        } else {
            null
        }
        val kind = input.kind
        val colony = colonies.create(
            ColonyInput(name = request.colonyName, origin = ColonyFormations.originOf(kind), originNotes = input.source.takeIf { kind == FormationKind.PURCHASED || kind == FormationKind.PACKAGE }?.trim()?.ifEmpty { null }),
            hiveId?.let { Placing(it, input.date) },
        ).saved()
        queenId?.let { queens.assign(it, QueenPlacing(colony.meta.id, input.date)).saved() }
        val formation = (input.copy(queenId = queenId).toEntity(stamp.newMeta(ids), colony.meta.id, today) as Validated.Valid).value
        formations.insert(formation.toEntity(syncedVersion = null))
        request.followUps.forEach { task ->
            tasks.create(TaskInput(colonyId = colony.meta.id, dueDate = task.dueDate, title = task.title, personId = task.personId)).saved()
        }
        return WriteResult.Saved(FormedColony(colony, formation))
    }

    /** The value of a saved write; a rejection ends the transaction. */
    private fun <T> WriteResult<T>.saved(): T = when (this) {
        is WriteResult.Saved -> value
        is WriteResult.Rejected -> throw Rollback(errors)
        WriteResult.NotFound -> throw Rollback(setOf(ValidationError.COLONY_NOT_FOUND))
    }

    override suspend fun merge(request: ColonyMergeRequest): WriteResult<ColonyFormation> {
        if (request.formation.kind != FormationKind.MERGE) return WriteResult.Rejected(setOf(ValidationError.FORMATION_KIND_NOT_MERGE))
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return try {
            db.withTransaction { combine(request, stamp, today) }
        } catch (rollback: Rollback) {
            WriteResult.Rejected(rollback.errors)
        }
    }

    private suspend fun combine(request: ColonyMergeRequest, stamp: RecordStamp, today: java.time.LocalDate): WriteResult<ColonyFormation> {
        val input = request.formation
        val stayingId = request.stayingColonyId
        (input.toEntity(stamp.newMeta(ids), stayingId, today) as? Validated.Invalid)?.let { throw Rollback(it.errors) }
        val mergedId = checkNotNull(input.motherColonyId)
        if (mergedId == stayingId) throw Rollback(setOf(ValidationError.FORMATION_MERGE_SAME_COLONY))
        val staying = db.colonyDao().findLive(stayingId)?.toDomain() ?: throw Rollback(setOf(ValidationError.COLONY_NOT_FOUND))
        val merged = db.colonyDao().findLive(mergedId)?.toDomain() ?: throw Rollback(setOf(ValidationError.COLONY_NOT_FOUND))
        if (staying.status != ColonyStatus.ACTIVE || merged.status != ColonyStatus.ACTIVE) throw Rollback(setOf(ValidationError.COLONY_NOT_ACTIVE))
        val assignments = queens.observeAssignments().first()
        val stayingQueen = Queens.current(stayingId, assignments)?.queenId
        val mergedQueen = Queens.current(mergedId, assignments)?.queenId
        // One queen continues; when the chosen colony has none, the other one's does.
        val ofMerged = if (request.continues == MergeQueen.OF_MERGED) mergedQueen != null else stayingQueen == null && mergedQueen != null
        val continuing = if (ofMerged) mergedQueen else stayingQueen
        if (ofMerged) {
            // QN-12: her old assignment closes, the colony's queen is replaced that day.
            queens.assign(checkNotNull(mergedQueen), QueenPlacing(stayingId, input.date, previousStatus = QueenStatus.REPLACED)).saved()
        } else if (mergedQueen != null) {
            queens.end(mergedId, input.date, QueenStatus.REPLACED).saved()
        }
        // HM-24: leaving ACTIVE closes the placement of the merged colony.
        colonies.update(
            mergedId,
            ColonyInput(merged.name, merged.origin, merged.originNotes, ColonyStatus.MERGED, merged.inspectionIntervalDays, merged.notes),
        ).saved()
        val record = input.copy(queenGiven = if (continuing != null) QueenGiven.QUEEN else QueenGiven.NONE, queenId = continuing)
        val formation = (record.toEntity(stamp.newMeta(ids), stayingId, today) as Validated.Valid).value
        formations.insert(formation.toEntity(syncedVersion = null))
        request.followUps.forEach { task ->
            tasks.create(TaskInput(colonyId = stayingId, dueDate = task.dueDate, title = task.title, personId = task.personId)).saved()
        }
        return WriteResult.Saved(formation)
    }

    override suspend fun update(id: UUID, input: ColonyFormationInput): WriteResult<ColonyFormation> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val row = formations.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val saved = row.toDomain()
            // CF-13, RS-32: kind, mother colony, queen and rearing series stay as they were saved.
            val kept = input.copy(
                kind = saved.kind, motherColonyId = saved.motherColonyId, queenGiven = saved.queenGiven, queenId = saved.queenId,
                rearingSeriesId = saved.rearingSeriesId,
            )
            kept.toEntity(stamp.touch(saved.meta), saved.colonyId, today)
                .saveWith { formations.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = formations.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val formation = row.toDomain()
            formations.update(formation.copy(meta = stamp.delete(formation.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }
}
