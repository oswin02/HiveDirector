package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.repository.TripRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TripInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class RoomTripRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : TripRepository {
    private val trips = db.tripDao()

    override fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<Trip>> =
        trips.observeBetween(from, to).map { rows -> rows.map { it.toDomain() } }

    override fun observeAll(): Flow<List<Trip>> = trips.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<Trip?> = trips.observeLiveById(id).map { it?.toDomain() }

    override suspend fun create(person: UUID, input: TripInput): WriteResult<Trip> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            input.toEntity(stamp.newMeta(ids), person, stamp.today(zones.zone()), createdBy = stamp.by).saveWith { trips.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: TripInput): WriteResult<Trip> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = trips.findLive(id) ?: return@withTransaction WriteResult.NotFound
            input.toEntity(stamp.touch(row.meta.toDomain()), row.personId, stamp.today(zones.zone()), row.createdBy)
                .saveWith { trips.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = trips.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val trip = row.toDomain()
            trips.update(trip.copy(meta = stamp.delete(trip.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }
}
