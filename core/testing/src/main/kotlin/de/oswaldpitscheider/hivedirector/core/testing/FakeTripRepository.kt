package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.repository.TripRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TripInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/** In-memory trips with the validation of [TripInput]. Today is [TODAY]. */
class FakeTripRepository : TripRepository {
    val trips = MutableStateFlow<List<Trip>>(emptyList())

    override fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<Trip>> =
        trips.map { list -> list.filter { it.date in from..to }.sortedByDescending { it.date } }

    override fun observeAll(): Flow<List<Trip>> = trips.map { list -> list.sortedByDescending { it.date } }

    override fun observe(id: UUID): Flow<Trip?> = trips.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(person: UUID, input: TripInput): WriteResult<Trip> = when (val result = input.toEntity(testMeta(), person, TODAY, TEST_DEVICE)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            trips.value = trips.value + result.value
            WriteResult.Saved(result.value)
        }
    }

    override suspend fun update(id: UUID, input: TripInput): WriteResult<Trip> {
        val existing = trips.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), existing.personId, TODAY, existing.createdBy)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                trips.value = trips.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (trips.value.none { it.meta.id == id }) return WriteResult.NotFound
        trips.value = trips.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
