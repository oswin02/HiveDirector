package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.TimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TimeEntryInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class RoomTimeEntryRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : TimeEntryRepository {
    private val entries = db.timeEntryDao()

    override fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<TimeEntry>> =
        entries.observeBetween(from, to).map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<TimeEntry?> = entries.observeLiveById(id).map { it?.toDomain() }

    override fun observePersons(): Flow<Set<UUID>> = entries.observePersons().map { it.toSet() }

    override suspend fun create(person: UUID, input: TimeEntryInput): WriteResult<TimeEntry> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            input.toEntity(stamp.newMeta(ids), person, stamp.today(zones.zone()), createdBy = stamp.by).saveWith { entries.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: TimeEntryInput): WriteResult<TimeEntry> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = entries.findLive(id) ?: return@withTransaction WriteResult.NotFound
            input.toEntity(stamp.touch(row.meta.toDomain()), row.personId, stamp.today(zones.zone()), row.createdBy)
                .saveWith { entries.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = entries.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val entry = row.toDomain()
            entries.update(entry.copy(meta = stamp.delete(entry.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }
}
