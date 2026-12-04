package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.validation.MatingStationInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** RS-28: a changed station with what the tasks of its series need: their texts and the person of this device. */
data class MatingStationRequest(val station: MatingStationInput, val texts: RearingTaskTexts, val personId: UUID?)

/** RS-28: a changed station and the number of tasks of series that changed with it. */
data class MatingStationUpdate(val station: MatingStation, val changedTasks: Int)

/** Mating stations typed by the beekeeper (RS-23, ADR 0113). Reads return live stations. */
interface MatingStationRepository {
    /** RS-23: all live stations, by name. */
    fun observeAll(): Flow<List<MatingStation>>

    fun observe(id: UUID): Flow<MatingStation?>

    suspend fun create(input: MatingStationInput): WriteResult<MatingStation>

    /** RS-26, RS-28: changes the station in its record and places the open station tasks of its series again. */
    suspend fun update(id: UUID, request: MatingStationRequest): WriteResult<MatingStationUpdate>

    /** RS-26: deletes the station; series keep what they copied from it, and their tasks. */
    suspend fun delete(id: UUID): WriteResult<Unit>
}
