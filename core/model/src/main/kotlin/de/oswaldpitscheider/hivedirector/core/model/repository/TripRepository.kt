package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.validation.TripInput
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/** The trips of the persons whose records are on this device (VL-02). Reads return live records only. */
interface TripRepository {
    /** The trips from [from] to [to], both included, newest first (VL-06). */
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<Trip>>

    /** All trips, for the suggestions of the trip form (VL-04, VL-05). */
    fun observeAll(): Flow<List<Trip>>

    fun observe(id: UUID): Flow<Trip?>

    suspend fun create(person: UUID, input: TripInput): WriteResult<Trip>

    /** The person of a trip does not change. */
    suspend fun update(id: UUID, input: TripInput): WriteResult<Trip>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
