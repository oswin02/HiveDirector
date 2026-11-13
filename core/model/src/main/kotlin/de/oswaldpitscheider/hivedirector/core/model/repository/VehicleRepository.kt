package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.validation.VehicleInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** The vehicles of the operation (VL-01). Reads return live records only. */
interface VehicleRepository {
    /** All vehicles by name, the inactive ones included; the trip form offers only the active ones. */
    fun observeAll(): Flow<List<Vehicle>>

    fun observe(id: UUID): Flow<Vehicle?>

    suspend fun create(input: VehicleInput): WriteResult<Vehicle>

    suspend fun update(id: UUID, input: VehicleInput): WriteResult<Vehicle>

    /** An inactive vehicle is offered no more but stays on the trips. */
    suspend fun setActive(id: UUID, active: Boolean): WriteResult<Vehicle>
}
