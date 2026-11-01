package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory hives with the repository rules HM-12 and HM-16. Not loaded until [hives] is set. */
class FakeHiveRepository : HiveRepository {
    val hives = MutableStateFlow<List<Hive>?>(null)

    /** Hives with an open placement, for HM-16. */
    val occupied = mutableSetOf<UUID>()
    val deleted = mutableListOf<UUID>()

    override fun observeAll(): Flow<List<Hive>> =
        hives.filterNotNull().map { list -> list.sortedBy { it.number.value.lowercase() } }

    override fun observe(id: UUID): Flow<Hive?> = hives.filterNotNull().map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: HiveInput, id: UUID?): WriteResult<Hive> {
        if (id != null && (id in deleted || hives.value.orEmpty().any { it.meta.id == id })) {
            return WriteResult.Rejected(setOf(ValidationError.HIVE_EXISTS))
        }
        return save(input, testMeta(id ?: UUID.randomUUID()))
    }

    override suspend fun isDeleted(id: UUID): Boolean = id in deleted

    override suspend fun update(id: UUID, input: HiveInput): WriteResult<Hive> {
        val existing = hives.value.orEmpty().find { it.meta.id == id } ?: return WriteResult.NotFound
        if (input.status == HiveStatus.RETIRED && id in occupied) return WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED))
        return save(input, existing.meta)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (hives.value.orEmpty().none { it.meta.id == id }) return WriteResult.NotFound
        if (id in occupied) return WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED))
        deleted += id
        hives.value = hives.value.orEmpty().filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(input: HiveInput, meta: RecordMeta): WriteResult<Hive> {
        val taken = hives.value.orEmpty().any {
            it.meta.id != meta.id && it.number.value.equals(input.number.trim(), ignoreCase = true)
        }
        if (taken) return WriteResult.Rejected(setOf(ValidationError.HIVE_NUMBER_TAKEN))
        return when (val result = input.toEntity(meta)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                hives.value = hives.value.orEmpty().filterNot { it.meta.id == meta.id } + result.value
                WriteResult.Saved(result.value)
            }
        }
    }
}
