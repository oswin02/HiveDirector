package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestAnalysisInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory analyses with the validation of the input; the batch must be in [harvest]. Today is [TODAY]. */
class FakeHarvestAnalysisRepository(private val harvest: FakeHarvestRepository = FakeHarvestRepository()) : HarvestAnalysisRepository {
    val analyses = MutableStateFlow<List<HarvestAnalysis>>(emptyList())

    override fun observeAll(): Flow<List<HarvestAnalysis>> = analyses.map { list -> list.sortedByDescending { it.date } }

    override fun observeOfBatch(batchId: UUID): Flow<List<HarvestAnalysis>> = observeAll().map { list -> list.filter { it.batchId == batchId } }

    override suspend fun create(input: HarvestAnalysisInput): WriteResult<HarvestAnalysis> = save(input, testMeta())

    override suspend fun update(id: UUID, input: HarvestAnalysisInput): WriteResult<HarvestAnalysis> {
        val existing = analyses.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input.copy(batchId = existing.batchId), existing.meta.touch(CHANGED_AT, TEST_DEVICE))
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (analyses.value.none { it.meta.id == id }) return WriteResult.NotFound
        analyses.value = analyses.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(input: HarvestAnalysisInput, meta: RecordMeta): WriteResult<HarvestAnalysis> {
        val errors = linkedSetOf<ValidationError>()
        if (harvest.batches.value.none { it.meta.id == input.batchId }) errors += ValidationError.BATCH_NOT_FOUND
        return when (val result = input.toEntity(meta, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(errors + result.errors)
            is Validated.Valid -> if (errors.isNotEmpty()) {
                WriteResult.Rejected(errors)
            } else {
                analyses.value = analyses.value.filterNot { it.meta.id == meta.id } + result.value
                WriteResult.Saved(result.value)
            }
        }
    }
}
