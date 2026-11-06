package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestRemovalInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory removals with the validation of the input (HV-13). Today is [TODAY]. */
class FakeHarvestRemovalRepository : HarvestRemovalRepository {
    val removals = MutableStateFlow<List<HarvestRemoval>>(emptyList())

    override fun observeAll(): Flow<List<HarvestRemoval>> = removals.map { list -> list.sortedByDescending { it.date } }

    override fun observeOfColony(colonyId: UUID): Flow<List<HarvestRemoval>> =
        observeAll().map { list -> list.filter { it.colonyId == colonyId } }

    override suspend fun create(input: HarvestRemovalInput, combWeight: Grams?): WriteResult<HarvestRemoval> =
        save(input.toEntity(testMeta(), TODAY, combWeight), extractionId = null)

    override suspend fun update(id: UUID, input: HarvestRemovalInput, combWeight: Grams?): WriteResult<HarvestRemoval> {
        val existing = removals.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val meta = existing.meta.copy(version = existing.meta.version + 1)
        return save(input.copy(colonyId = existing.colonyId).toEntity(meta, TODAY, combWeight), existing.extractionId)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (removals.value.none { it.meta.id == id }) return WriteResult.NotFound
        removals.value = removals.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(result: Validated<HarvestRemoval>, extractionId: UUID?): WriteResult<HarvestRemoval> = when (result) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            val removal = result.value.copy(extractionId = extractionId)
            removals.value = removals.value.filterNot { it.meta.id == removal.meta.id } + removal
            WriteResult.Saved(removal)
        }
    }
}
