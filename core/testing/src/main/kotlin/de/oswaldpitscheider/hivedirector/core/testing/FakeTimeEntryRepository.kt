package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.repository.TimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TimeEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/** In-memory time entries with the validation of [TimeEntryInput]. Today is [TODAY]. */
class FakeTimeEntryRepository : TimeEntryRepository {
    val entries = MutableStateFlow<List<TimeEntry>>(emptyList())

    override fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<TimeEntry>> =
        entries.map { list -> list.filter { it.date in from..to }.sortedByDescending { it.date } }

    override fun observe(id: UUID): Flow<TimeEntry?> = entries.map { list -> list.find { it.meta.id == id } }

    override fun observePersons(): Flow<Set<UUID>> = entries.map { list -> list.map { it.personId }.toSet() }

    override suspend fun create(person: UUID, input: TimeEntryInput): WriteResult<TimeEntry> = when (val result = input.toEntity(testMeta(), person, TODAY, TEST_DEVICE)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            entries.value = entries.value + result.value
            WriteResult.Saved(result.value)
        }
    }

    override suspend fun update(id: UUID, input: TimeEntryInput): WriteResult<TimeEntry> {
        val existing = entries.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), existing.personId, TODAY, existing.createdBy)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                entries.value = entries.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (entries.value.none { it.meta.id == id }) return WriteResult.NotFound
        entries.value = entries.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
