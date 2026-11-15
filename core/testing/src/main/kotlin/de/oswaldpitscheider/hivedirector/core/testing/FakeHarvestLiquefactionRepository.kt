package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestLiquefactionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestLiquefactionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory liquefactions with the validation of the input; the batch must be in [harvest]. Today is [TODAY]. */
class FakeHarvestLiquefactionRepository(private val harvest: FakeHarvestRepository = FakeHarvestRepository()) : HarvestLiquefactionRepository {
    val liquefactions = MutableStateFlow<List<HarvestLiquefaction>>(emptyList())

    override fun observeAll(): Flow<List<HarvestLiquefaction>> = liquefactions.map { list -> list.sortedByDescending { it.date } }

    override fun observeOfBatch(batchId: UUID): Flow<List<HarvestLiquefaction>> = observeAll().map { list -> list.filter { it.batchId == batchId } }

    override suspend fun create(input: HarvestLiquefactionInput): WriteResult<HarvestLiquefaction> = save(input, testMeta())

    override suspend fun update(id: UUID, input: HarvestLiquefactionInput): WriteResult<HarvestLiquefaction> {
        val existing = liquefactions.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input.copy(batchId = existing.batchId), existing.meta.touch(CHANGED_AT, TEST_DEVICE))
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (liquefactions.value.none { it.meta.id == id }) return WriteResult.NotFound
        liquefactions.value = liquefactions.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(input: HarvestLiquefactionInput, meta: RecordMeta): WriteResult<HarvestLiquefaction> {
        val errors = linkedSetOf<ValidationError>()
        if (harvest.batches.value.none { it.meta.id == input.batchId }) errors += ValidationError.BATCH_NOT_FOUND
        return when (val result = input.toEntity(meta, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(errors + result.errors)
            is Validated.Valid -> if (errors.isNotEmpty()) {
                WriteResult.Rejected(errors)
            } else {
                liquefactions.value = liquefactions.value.filterNot { it.meta.id == meta.id } + result.value
                WriteResult.Saved(result.value)
            }
        }
    }
}
