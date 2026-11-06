package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory containers with the unique name of HV-26, in natural order. */
class FakeHarvestContainerRepository : HarvestContainerRepository {
    val containers = MutableStateFlow<List<HarvestContainer>>(emptyList())
    val deleted = mutableListOf<UUID>()

    override fun observeAll(): Flow<List<HarvestContainer>> = containers.map { list -> list.sortedWith(compareBy(NaturalOrder) { it.name }) }

    override suspend fun create(input: HarvestContainerInput, id: UUID?): WriteResult<HarvestContainer> =
        if (id != null && (id in deleted || containers.value.any { it.meta.id == id })) {
            WriteResult.Rejected(setOf(ValidationError.CONTAINER_NAME_TAKEN))
        } else {
            save(input, testMeta(id ?: UUID.randomUUID()))
        }

    override suspend fun update(id: UUID, input: HarvestContainerInput): WriteResult<HarvestContainer> {
        val existing = containers.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input, existing.meta.copy(version = existing.meta.version + 1))
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (containers.value.none { it.meta.id == id }) return WriteResult.NotFound
        deleted += id
        containers.value = containers.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    override suspend fun isDeleted(id: UUID): Boolean = id in deleted

    private fun save(input: HarvestContainerInput, meta: de.oswaldpitscheider.hivedirector.core.model.RecordMeta): WriteResult<HarvestContainer> =
        when (val result = input.toEntity(meta)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                val taken = containers.value.any { it.meta.id != meta.id && it.name.equals(result.value.name, ignoreCase = true) }
                if (taken) {
                    WriteResult.Rejected(setOf(ValidationError.CONTAINER_NAME_TAKEN))
                } else {
                    containers.value = containers.value.filterNot { it.meta.id == meta.id } + result.value
                    WriteResult.Saved(result.value)
                }
            }
        }
}
