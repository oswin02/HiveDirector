package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.validation.TimeEntryInput
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

/** The working time of the persons whose records are on this device (TT-01). Reads return live records only. */
interface TimeEntryRepository {
    /** The entries from [from] to [to], both included, newest day first (TT-04). */
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<TimeEntry>>

    fun observe(id: UUID): Flow<TimeEntry?>

    /** The persons with at least one entry: the filter by person is offered only for several (TT-04). */
    fun observePersons(): Flow<Set<UUID>>

    suspend fun create(person: UUID, input: TimeEntryInput): WriteResult<TimeEntry>

    /** The person of an entry does not change (TT-01). */
    suspend fun update(id: UUID, input: TimeEntryInput): WriteResult<TimeEntry>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
