package de.oswaldpitscheider.hivedirector.feature.harvest

import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestRemovals
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestExtractionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory extractions that give their removals the extraction id (HV-22). Today is [TODAY]. */
class FakeHarvestExtractionRepository(
    private val removals: FakeHarvestRemovalRepository = FakeHarvestRemovalRepository(),
    private val harvest: FakeHarvestRepository = FakeHarvestRepository(),
) : HarvestExtractionRepository {
    val extractions = MutableStateFlow<List<HarvestExtraction>>(emptyList())

    override fun observeAll(): Flow<List<HarvestExtraction>> = extractions.map { list -> list.sortedByDescending { it.date } }

    override fun observeOfBatch(batchId: UUID): Flow<List<HarvestExtraction>> = observeAll().map { list -> list.filter { it.batchId == batchId } }

    override suspend fun record(input: HarvestExtractionInput, removalIds: Set<UUID>): WriteResult<HarvestExtraction> =
        save(input, testMeta(), removalIds, isNew = true)

    override suspend fun update(id: UUID, input: HarvestExtractionInput, removalIds: Set<UUID>): WriteResult<HarvestExtraction> {
        val existing = extractions.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input.copy(batchId = existing.batchId), existing.meta.copy(version = existing.meta.version + 1), removalIds, isNew = false)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (extractions.value.none { it.meta.id == id }) return WriteResult.NotFound
        extractions.value = extractions.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(input: HarvestExtractionInput, meta: de.oswaldpitscheider.hivedirector.core.model.RecordMeta, removalIds: Set<UUID>, isNew: Boolean): WriteResult<HarvestExtraction> {
        val errors = mutableSetOf<ValidationError>()
        if (harvest.batches.value.none { it.meta.id == input.batchId }) errors += ValidationError.BATCH_NOT_FOUND
        val open = HarvestRemovals.open(removals.removals.value, extractions.value).map { it.meta.id }.toSet()
        val own = HarvestRemovals.of(meta.id, removals.removals.value).map { it.meta.id }.toSet()
        if (removalIds.any { it !in open && it !in own }) errors += ValidationError.REMOVAL_NOT_AVAILABLE
        val extraction = when (val result = input.toEntity(meta, TODAY)) {
            is Validated.Invalid -> return WriteResult.Rejected(result.errors + errors)
            is Validated.Valid -> result.value
        }
        if (errors.isNotEmpty()) return WriteResult.Rejected(errors)
        extractions.value = extractions.value.filterNot { it.meta.id == meta.id } + extraction
        removals.removals.value = removals.removals.value.map { removal ->
            when {
                removal.meta.id in removalIds -> removal.copy(extractionId = meta.id)
                removal.extractionId == meta.id -> removal.copy(extractionId = null)
                else -> removal
            }
        }
        return WriteResult.Saved(extraction)
    }
}
