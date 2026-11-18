package de.oswaldpitscheider.hivedirector.core.data.repository

import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.BreedingAssessments
import de.oswaldpitscheider.hivedirector.core.model.repository.BreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.BreedingAssessmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomBreedingAssessmentRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : BreedingAssessmentRepository {
    private val rows = db.breedingAssessmentDao()

    override fun observeAll(): Flow<List<BreedingAssessment>> = rows.observeLive().map { list -> list.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<BreedingAssessment?> = rows.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: BreedingAssessmentInput): WriteResult<BreedingAssessment> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            if (db.colonyDao().findLive(input.colonyId) == null) return@withTransaction WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND))
            val id = BreedingAssessments.id(input.colonyId, input.year)
            val existing = rows.find(id)
            if (existing != null && existing.meta.deletedAt == null) return@withTransaction WriteResult.Rejected(setOf(ValidationError.ASSESSMENT_YEAR_TAKEN))
            // One deleted earlier is made live again with a higher version, so the other devices take it over.
            val meta = if (existing == null) stamp.newMeta(ids).copy(id = id) else existing.meta.toDomain().let { it.copy(version = it.version + 1, updatedAt = stamp.at.truncatedTo(java.time.temporal.ChronoUnit.MILLIS), updatedBy = stamp.by, deletedAt = null) }
            input.toEntity(meta, today).saveWith { assessment ->
                if (existing == null) rows.insert(assessment.toEntity(syncedVersion = null)) else rows.update(assessment.toEntity(existing.meta.syncedVersion))
            }
        }
    }

    override suspend fun update(id: UUID, input: BreedingAssessmentInput): WriteResult<BreedingAssessment> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return db.withTransaction {
            val row = rows.findLive(id) ?: return@withTransaction WriteResult.NotFound
            input.copy(colonyId = row.colonyId, year = row.year).toEntity(stamp.touch(row.meta.toDomain()), today)
                .saveWith { rows.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = rows.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val assessment = row.toDomain()
            rows.update(assessment.copy(meta = stamp.delete(assessment.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }
}
