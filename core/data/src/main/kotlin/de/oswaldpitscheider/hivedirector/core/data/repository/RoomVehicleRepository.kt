package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.VehicleEntity
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.repository.VehicleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.VehicleInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomVehicleRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : VehicleRepository {
    private val vehicles = db.vehicleDao()

    override fun observeAll(): Flow<List<Vehicle>> = vehicles.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<Vehicle?> = vehicles.observeLiveById(id).map { it?.toDomain() }

    override suspend fun create(input: VehicleInput): WriteResult<Vehicle> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            input.toEntity(stamp.newMeta(ids), active = true).saveWith { vehicles.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: VehicleInput): WriteResult<Vehicle> = change(id) { row, stamp ->
        input.toEntity(stamp.touch(row.meta.toDomain()), row.active)
    }

    override suspend fun setActive(id: UUID, active: Boolean): WriteResult<Vehicle> = change(id) { row, stamp ->
        VehicleInput(row.name, row.plate).toEntity(stamp.touch(row.meta.toDomain()), active)
    }

    private suspend fun change(
        id: UUID,
        build: (row: VehicleEntity, stamp: RecordStamp) -> Validated<Vehicle>,
    ): WriteResult<Vehicle> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = vehicles.findLive(id) ?: return@withTransaction WriteResult.NotFound
            build(row, stamp).saveWith { vehicles.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }
}
