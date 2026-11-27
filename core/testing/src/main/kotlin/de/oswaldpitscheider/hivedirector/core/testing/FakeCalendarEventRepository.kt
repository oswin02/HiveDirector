package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.repository.CalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CalendarEventInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory events with the validation of [CalendarEventInput]. */
class FakeCalendarEventRepository : CalendarEventRepository {
    val events = MutableStateFlow<List<CalendarEvent>>(emptyList())

    override fun observeAll(): Flow<List<CalendarEvent>> = events.map { list -> list.sortedWith(compareBy({ it.startDate }, { it.startTime }, { it.title })) }

    override fun observe(id: UUID): Flow<CalendarEvent?> = events.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: CalendarEventInput): WriteResult<CalendarEvent> =
        when (val result = input.toEntity(testMeta())) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                events.value = events.value + result.value
                WriteResult.Saved(result.value)
            }
        }

    override suspend fun update(id: UUID, input: CalendarEventInput): WriteResult<CalendarEvent> {
        val existing = events.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE))) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                events.value = events.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (events.value.none { it.meta.id == id }) return WriteResult.NotFound
        events.value = events.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
