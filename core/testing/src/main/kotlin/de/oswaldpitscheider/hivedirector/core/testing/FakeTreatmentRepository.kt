package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory treatments with the validation of [TreatmentInput]. Today is [TODAY]. */
class FakeTreatmentRepository : TreatmentRepository {
    val treatments = MutableStateFlow<List<Treatment>>(emptyList())

    override fun observeAll(): Flow<List<Treatment>> = treatments

    override fun observeOfColony(colonyId: UUID): Flow<List<Treatment>> =
        treatments.map { list -> list.filter { it.colonyId == colonyId }.sortedByDescending { it.date } }

    override fun observe(id: UUID): Flow<Treatment?> = treatments.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: TreatmentInput): WriteResult<Treatment> = save(input.toEntity(testMeta(), TODAY))

    override suspend fun update(id: UUID, input: TreatmentInput): WriteResult<Treatment> {
        val existing = treatments.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), TODAY))
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (treatments.value.none { it.meta.id == id }) return WriteResult.NotFound
        treatments.value = treatments.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(result: Validated<Treatment>): WriteResult<Treatment> = when (result) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            treatments.value = treatments.value.filterNot { it.meta.id == result.value.meta.id } + result.value
            WriteResult.Saved(result.value)
        }
    }
}
