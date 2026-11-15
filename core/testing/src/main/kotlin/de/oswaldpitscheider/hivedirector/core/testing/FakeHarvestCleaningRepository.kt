package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestCleaningRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestCleaningInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory cleanings with the validation of the input. Today is [TODAY]. */
class FakeHarvestCleaningRepository : HarvestCleaningRepository {
    val cleanings = MutableStateFlow<List<HarvestCleaning>>(emptyList())

    override fun observeAll(): Flow<List<HarvestCleaning>> = cleanings.map { list -> list.sortedByDescending { it.date } }

    override suspend fun find(id: UUID): HarvestCleaning? = cleanings.value.find { it.meta.id == id }

    override suspend fun create(input: HarvestCleaningInput): WriteResult<HarvestCleaning> = save(input, testMeta())

    override suspend fun update(id: UUID, input: HarvestCleaningInput): WriteResult<HarvestCleaning> {
        val existing = cleanings.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input, existing.meta.touch(CHANGED_AT, TEST_DEVICE))
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (cleanings.value.none { it.meta.id == id }) return WriteResult.NotFound
        cleanings.value = cleanings.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(input: HarvestCleaningInput, meta: RecordMeta): WriteResult<HarvestCleaning> = when (val result = input.toEntity(meta, TODAY)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            cleanings.value = cleanings.value.filterNot { it.meta.id == meta.id } + result.value
            WriteResult.Saved(result.value)
        }
    }
}
