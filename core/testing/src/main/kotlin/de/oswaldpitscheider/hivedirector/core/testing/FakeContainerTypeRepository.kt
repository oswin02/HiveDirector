package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.ContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ContainerTypeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory container types with the rules of HV-28, in natural order; a type is in use when a container of [containers] has it. */
class FakeContainerTypeRepository(private val containers: FakeHarvestContainerRepository = FakeHarvestContainerRepository()) : ContainerTypeRepository {
    val types = MutableStateFlow<List<ContainerType>>(emptyList())

    override fun observeAll(): Flow<List<ContainerType>> = types.map { list -> list.sortedWith(compareBy(NaturalOrder) { it.name }) }

    override fun observeUsage(): Flow<Map<UUID, Int>> =
        containers.containers.map { list -> list.mapNotNull { it.typeId }.groupingBy { it }.eachCount() }

    override suspend fun create(input: ContainerTypeInput): WriteResult<ContainerType> = save(input, testMeta())

    override suspend fun update(id: UUID, input: ContainerTypeInput): WriteResult<ContainerType> {
        val existing = types.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input, existing.meta.copy(version = existing.meta.version + 1))
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (types.value.none { it.meta.id == id }) return WriteResult.NotFound
        if (containers.containers.value.any { it.typeId == id }) return WriteResult.Rejected(setOf(ValidationError.CONTAINER_TYPE_IN_USE))
        types.value = types.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(input: ContainerTypeInput, meta: RecordMeta): WriteResult<ContainerType> = when (val result = input.toEntity(meta)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            val taken = types.value.any { it.meta.id != meta.id && it.name.equals(result.value.name, ignoreCase = true) }
            if (taken) {
                WriteResult.Rejected(setOf(ValidationError.CONTAINER_TYPE_NAME_TAKEN))
            } else {
                types.value = types.value.filterNot { it.meta.id == meta.id } + result.value
                WriteResult.Saved(result.value)
            }
        }
    }
}
