package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.OwnHiveTypeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * In-memory own hive types with the rules of HT-04 and HT-06, in natural order. A type is in use when a hive of
 * [hives] has it.
 */
class FakeOwnHiveTypeRepository(private val hives: FakeHiveRepository = FakeHiveRepository()) : OwnHiveTypeRepository {
    val types = MutableStateFlow<List<OwnHiveType>>(emptyList())

    override fun observeAll(): Flow<List<OwnHiveType>> = types.map { list -> list.sortedWith(compareBy(NaturalOrder) { it.name }) }

    override fun observeUsage(): Flow<Map<UUID, Int>> =
        hives.hives.map { list -> list.orEmpty().mapNotNull { it.ownTypeId }.groupingBy { it }.eachCount() }

    override suspend fun create(input: OwnHiveTypeInput): WriteResult<OwnHiveType> = save(input, testMeta())

    override suspend fun update(id: UUID, input: OwnHiveTypeInput): WriteResult<OwnHiveType> {
        val existing = types.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input, existing.meta.copy(version = existing.meta.version + 1))
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (types.value.none { it.meta.id == id }) return WriteResult.NotFound
        if (hives.hives.value.orEmpty().any { it.ownTypeId == id }) return WriteResult.Rejected(setOf(ValidationError.OWN_TYPE_IN_USE))
        types.value = types.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(input: OwnHiveTypeInput, meta: RecordMeta): WriteResult<OwnHiveType> = when (val result = input.toEntity(meta)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            val taken = types.value.any { it.meta.id != meta.id && it.name.equals(result.value.name, ignoreCase = true) }
            if (taken) {
                WriteResult.Rejected(setOf(ValidationError.OWN_TYPE_NAME_TAKEN))
            } else {
                types.value = types.value.filterNot { it.meta.id == meta.id } + result.value
                WriteResult.Saved(result.value)
            }
        }
    }
}

fun ownType(name: String): OwnHiveType = OwnHiveType(testMeta(), name)
