package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.validation.CalendarEventInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Events of the operation (CA-01). Reads return live events, and only those of live colonies (CA-03). */
interface CalendarEventRepository {
    /** All events, by start date. */
    fun observeAll(): Flow<List<CalendarEvent>>

    fun observe(id: UUID): Flow<CalendarEvent?>

    suspend fun create(input: CalendarEventInput): WriteResult<CalendarEvent>

    /** Increases the version (CA-02). */
    suspend fun update(id: UUID, input: CalendarEventInput): WriteResult<CalendarEvent>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
