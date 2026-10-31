package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class RoomTreatmentRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : TreatmentRepository {
    private val treatments = db.treatmentDao()

    override fun observeAll(): Flow<List<Treatment>> = treatments.observeLive().map { rows -> rows.map { it.toDomain() } }

    override fun observeOfColony(colonyId: UUID): Flow<List<Treatment>> =
        treatments.observeLiveOfColony(colonyId).map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<Treatment?> = treatments.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: TreatmentInput): WriteResult<Treatment> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { treatments.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: TreatmentInput): WriteResult<Treatment> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = treatments.findLive(id) ?: return@withTransaction WriteResult.NotFound
            validate(input, stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()))
                .saveWith { treatments.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = treatments.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val treatment = row.toDomain()
            treatments.update(treatment.copy(meta = stamp.delete(treatment.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun validate(input: TreatmentInput, meta: RecordMeta, today: LocalDate): Validated<Treatment> {
        val colonyLive = db.colonyDao().findLive(input.colonyId) != null
        return input.toEntity(meta, today).withRules {
            if (!colonyLive) add(ValidationError.COLONY_NOT_FOUND)
        }
    }
}
