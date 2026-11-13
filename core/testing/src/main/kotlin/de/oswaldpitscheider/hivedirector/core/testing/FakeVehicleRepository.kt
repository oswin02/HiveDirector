package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.repository.VehicleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.VehicleInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory vehicles with the validation of [VehicleInput]. */
class FakeVehicleRepository : VehicleRepository {
    val vehicles = MutableStateFlow<List<Vehicle>>(emptyList())

    override fun observeAll(): Flow<List<Vehicle>> = vehicles.map { list -> list.sortedBy { it.name.lowercase() } }

    override fun observe(id: UUID): Flow<Vehicle?> = vehicles.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: VehicleInput): WriteResult<Vehicle> = when (val result = input.toEntity(testMeta(), active = true)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            vehicles.value = vehicles.value + result.value
            WriteResult.Saved(result.value)
        }
    }

    override suspend fun update(id: UUID, input: VehicleInput): WriteResult<Vehicle> = change(id) { input.toEntity(it.meta.touch(CHANGED_AT, TEST_DEVICE), it.active) }

    override suspend fun setActive(id: UUID, active: Boolean): WriteResult<Vehicle> = change(id) { Validated.Valid(it.copy(active = active)) }

    private fun change(id: UUID, build: (Vehicle) -> Validated<Vehicle>): WriteResult<Vehicle> {
        val existing = vehicles.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = build(existing)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                vehicles.value = vehicles.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }
}
