package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestFillingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestFillingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory fillings with the validation of the input; the batch must be in [harvest]. Today is [TODAY]. */
class FakeHarvestFillingRepository(private val harvest: FakeHarvestRepository = FakeHarvestRepository()) : HarvestFillingRepository {
    val fillings = MutableStateFlow<List<HarvestFilling>>(emptyList())

    override fun observeAll(): Flow<List<HarvestFilling>> = fillings.map { list -> list.sortedByDescending { it.date } }

    override fun observeOfBatch(batchId: UUID): Flow<List<HarvestFilling>> = observeAll().map { list -> list.filter { it.batchId == batchId } }

    override suspend fun create(input: HarvestFillingInput): WriteResult<HarvestFilling> = save(input, testMeta())

    override suspend fun update(id: UUID, input: HarvestFillingInput): WriteResult<HarvestFilling> {
        val existing = fillings.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input.copy(batchId = existing.batchId), existing.meta.touch(CHANGED_AT, TEST_DEVICE))
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (fillings.value.none { it.meta.id == id }) return WriteResult.NotFound
        fillings.value = fillings.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(input: HarvestFillingInput, meta: RecordMeta): WriteResult<HarvestFilling> {
        val errors = linkedSetOf<ValidationError>()
        if (harvest.batches.value.none { it.meta.id == input.batchId }) errors += ValidationError.BATCH_NOT_FOUND
        return when (val result = input.toEntity(meta, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(errors + result.errors)
            is Validated.Valid -> if (errors.isNotEmpty()) {
                WriteResult.Rejected(errors)
            } else {
                fillings.value = fillings.value.filterNot { it.meta.id == meta.id } + result.value
                WriteResult.Saved(result.value)
            }
        }
    }
}
