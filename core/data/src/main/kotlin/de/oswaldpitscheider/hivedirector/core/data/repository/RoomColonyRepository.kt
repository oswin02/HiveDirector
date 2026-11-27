package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.ColonyPlacementEntity
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyNames
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyPlacementInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class RoomColonyRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : ColonyRepository {
    private val colonies = db.colonyDao()
    private val placements = db.colonyPlacementDao()
    private val hives = db.hiveDao()

    /** LO-07: in natural order. */
    override fun observeAll(): Flow<List<Colony>> =
        colonies.observeLive().map { rows -> rows.map { it.toDomain() }.sortedWith(compareBy(nullsLast(NaturalOrder)) { it.name }) }

    override fun observe(id: UUID): Flow<Colony?> = colonies.observeLive(id).map { it?.toDomain() }

    override fun observeDisplayNames(): Flow<Map<UUID, String>> =
        combine(observeAll(), observeOpenPlacements(), hives.observeLive()) { colonyList, open, hiveRows ->
            ColonyNames.displayNames(colonyList, open, hiveRows.associate { it.hive.meta.id to it.hive.number })
        }

    override fun observePlacements(colonyId: UUID): Flow<List<ColonyPlacement>> =
        placements.observeLiveOfColony(colonyId).map { rows -> rows.map { it.toDomain() } }

    override fun observePlacementsOfHive(hiveId: UUID): Flow<List<ColonyPlacement>> =
        placements.observeLiveOfHive(hiveId).map { rows -> rows.map { it.toDomain() } }

    override fun observeAllPlacements(): Flow<List<ColonyPlacement>> =
        placements.observeAllLive().map { rows -> rows.map { it.toDomain() } }

    override fun observeOpenPlacements(): Flow<List<ColonyPlacement>> =
        placements.observeLiveOpen().map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(input: ColonyInput, placing: Placing?): WriteResult<Colony> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val colony = when (val validated = input.toEntity(stamp.newMeta(ids), today)) {
                is Validated.Invalid -> return@withTransaction WriteResult.Rejected(validated.errors)
                is Validated.Valid -> validated.value
            }
            val placement = placing?.let {
                when (val checked = checkPlacing(colony, openPlacement = null, it, stamp, today)) {
                    is Validated.Invalid -> return@withTransaction WriteResult.Rejected(checked.errors)
                    is Validated.Valid -> checked.value
                }
            }
            colonies.insert(colony.toEntity(syncedVersion = null))
            placement?.let { placements.insert(it.toEntity(syncedVersion = null)) }
            WriteResult.Saved(colony)
        }
    }

    override suspend fun update(id: UUID, input: ColonyInput): WriteResult<Colony> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val row = colonies.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val previous = row.toDomain()
            val colony = when (val validated = input.toEntity(stamp.touch(previous.meta), today)) {
                is Validated.Invalid -> return@withTransaction WriteResult.Rejected(validated.errors)
                // BT-12, RM-42: the form carries neither the exclusion nor the skipped inspection; they stay.
                is Validated.Valid -> validated.value.copy(breedingExclusion = previous.breedingExclusion, inspectionSkippedOn = previous.inspectionSkippedOn)
            }
            colonies.update(colony.toEntity(row.meta.syncedVersion))
            // HM-24: leaving ACTIVE closes the open placement today. HM-27: returning reopens nothing.
            if (previous.status == ColonyStatus.ACTIVE && colony.status != ColonyStatus.ACTIVE) {
                placements.findOpenOfColony(id).forEach { close(it, today, stamp) }
            }
            WriteResult.Saved(colony)
        }
    }

    override suspend fun setBreedingExclusion(id: UUID, exclusion: BreedingExclusion?): WriteResult<Colony> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = colonies.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val colony = row.toDomain().let { it.copy(meta = stamp.touch(it.meta), breedingExclusion = exclusion) }
            colonies.update(colony.toEntity(row.meta.syncedVersion))
            WriteResult.Saved(colony)
        }
    }

    override suspend fun skipInspections(ids: List<UUID>, on: LocalDate) {
        val stamp = stamp(clock, devices)
        db.withTransaction {
            ids.distinct().forEach { id ->
                val row = colonies.findLive(id) ?: return@forEach
                val colony = row.toDomain().let { it.copy(meta = stamp.touch(it.meta), inspectionSkippedOn = on) }
                colonies.update(colony.toEntity(row.meta.syncedVersion))
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> = deleteAll(listOf(id))

    override suspend fun deleteAll(ids: List<UUID>): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            // LF-21: all or none, so every colony is looked up before the first one is written.
            val rows = ids.distinct().map { colonies.findLive(it) ?: return@withTransaction WriteResult.NotFound }
            rows.forEach { row ->
                val colony = row.toDomain()
                val id = colony.meta.id
                colonies.update(colony.copy(meta = stamp.delete(colony.meta)).toEntity(row.meta.syncedVersion))
                // HM-25: the cascade shares the colony's deletedAt, so it can be restored together (ADR 0010).
                // Harvest entries keep their soft reference.
                placements.deleteLiveOfColony(id, stamp.at, stamp.by)
                db.queenDao().deleteLiveAssignmentsOfColony(id, stamp.at, stamp.by)
                db.varroaTestDao().deleteLiveOfColony(id, stamp.at, stamp.by)
                db.breedingAssessmentDao().deleteLiveOfColony(id, stamp.at, stamp.by)
                db.colonyFormationDao().deleteLiveOfColony(id, stamp.at, stamp.by)
                db.combChangeDao().deleteLiveOfColony(id, stamp.at, stamp.by)
                db.feedingDao().deleteLiveOfColony(id, stamp.at, stamp.by)
                db.calendarEventDao().deleteLiveOfColony(id, stamp.at, stamp.by)
                db.attachmentDao().deleteLiveOfColony(id, stamp.at, stamp.by)
                db.inspectionDao().deleteLiveOfColony(id, stamp.at, stamp.by)
                db.treatmentDao().deleteLiveOfColony(id, stamp.at, stamp.by)
                db.taskDao().deleteLiveOfColony(id, stamp.at, stamp.by)
            }
            WriteResult.Saved(Unit)
        }
    }

    override suspend fun place(colonyId: UUID, placing: Placing): WriteResult<ColonyPlacement> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val colony = colonies.findLive(colonyId)?.toDomain() ?: return@withTransaction WriteResult.NotFound
            val open = placements.findOpenOfColony(colonyId).firstOrNull()
            when (val checked = checkPlacing(colony, open, placing, stamp, today, expectPlaced = false)) {
                is Validated.Invalid -> WriteResult.Rejected(checked.errors)
                is Validated.Valid -> {
                    placements.insert(checked.value.toEntity(syncedVersion = null))
                    WriteResult.Saved(checked.value)
                }
            }
        }
    }

    override suspend fun move(colonyId: UUID, toHiveId: UUID, on: LocalDate): WriteResult<ColonyPlacement> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val colony = colonies.findLive(colonyId)?.toDomain() ?: return@withTransaction WriteResult.NotFound
            val open = placements.findOpenOfColony(colonyId).firstOrNull()
            when (val checked = checkPlacing(colony, open, Placing(toHiveId, on), stamp, today, expectPlaced = true)) {
                is Validated.Invalid -> WriteResult.Rejected(checked.errors)
                is Validated.Valid -> {
                    // HM-30: both writes run in this transaction; if the insert fails, the close is rolled back.
                    close(checkNotNull(open), on, stamp)
                    placements.insert(checked.value.toEntity(syncedVersion = null))
                    WriteResult.Saved(checked.value)
                }
            }
        }
    }

    /**
     * Checks every rule for putting [colony] into a hive and builds the new placement (HM-31, HM-32, HM-36–38).
     * With [expectPlaced], [openPlacement] is closed on the same date (a move); otherwise there must be none.
     */
    private suspend fun checkPlacing(
        colony: Colony,
        openPlacement: ColonyPlacementEntity?,
        placing: Placing,
        stamp: RecordStamp,
        today: LocalDate,
        expectPlaced: Boolean = false,
    ): Validated<ColonyPlacement> {
        val from = placing.from ?: today
        val placement = ColonyPlacementInput(colony.meta.id, placing.hiveId, from).toEntity(stamp.newMeta(ids), today)
        val errors = linkedSetOf<ValidationError>()
        if (placement is Validated.Invalid) errors += placement.errors
        if (colony.status != ColonyStatus.ACTIVE) errors += ValidationError.COLONY_NOT_ACTIVE // HM-37
        when {
            expectPlaced && openPlacement == null -> errors += ValidationError.COLONY_NOT_PLACED
            expectPlaced && openPlacement != null -> {
                val closed = ColonyPlacementInput(colony.meta.id, openPlacement.hiveId, openPlacement.fromDate, from)
                    .toEntity(openPlacement.meta.toDomain(), today)
                if (closed is Validated.Invalid) errors += closed.errors // HM-36: not before its start
            }
            !expectPlaced && openPlacement != null -> errors += ValidationError.COLONY_ALREADY_PLACED // HM-32
        }
        // HM-38: closed placements of the hive and of the colony must have ended by the new start date.
        // Open ones are covered by HM-31 and HM-32; the one a move closes ends on that date.
        val earlier = placements.findLiveOfHive(placing.hiveId) + placements.findLiveOfColony(colony.meta.id)
        if (earlier.any { it.toDate != null && it.toDate > from }) errors += ValidationError.PLACEMENT_OVERLAPS
        val hive = hives.findLive(placing.hiveId)
        when {
            hive == null -> errors += ValidationError.HIVE_NOT_FOUND
            hive.status == HiveStatus.RETIRED.code -> errors += ValidationError.HIVE_RETIRED // HM-31
            hives.hasOpenPlacement(placing.hiveId) -> errors += ValidationError.HIVE_OCCUPIED // HM-31
        }
        return if (errors.isEmpty()) placement else Validated.Invalid(errors)
    }

    private suspend fun close(row: ColonyPlacementEntity, on: LocalDate, stamp: RecordStamp) {
        val placement = row.toDomain()
        placements.update(placement.copy(meta = stamp.touch(placement.meta), to = on).toEntity(row.meta.syncedVersion))
    }
}
