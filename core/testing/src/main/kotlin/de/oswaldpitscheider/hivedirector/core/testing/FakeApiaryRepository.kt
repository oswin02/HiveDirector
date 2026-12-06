package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory apiaries, in natural order like the repository (LO-07). Stays "not loaded" until [apiaries] is set, so tests can see the loading state. */
class FakeApiaryRepository : ApiaryRepository {
    val apiaries = MutableStateFlow<List<Apiary>?>(null)
    val deleted = mutableListOf<UUID>()

    override fun observeAll(): Flow<List<Apiary>> = apiaries.filterNotNull().map { list -> list.sortedWith(compareBy(NaturalOrder) { it.name }) }

    override fun observe(id: UUID): Flow<Apiary?> = apiaries.filterNotNull().map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: ApiaryInput): WriteResult<Apiary> = save(input, testMeta())

    override suspend fun update(id: UUID, input: ApiaryInput): WriteResult<Apiary> {
        val existing = apiaries.value.orEmpty().find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input, existing.meta)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (apiaries.value.orEmpty().none { it.meta.id == id }) return WriteResult.NotFound
        deleted += id
        apiaries.value = apiaries.value.orEmpty().filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(input: ApiaryInput, meta: RecordMeta): WriteResult<Apiary> =
        when (val result = input.toEntity(meta)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                apiaries.value = apiaries.value.orEmpty().filterNot { it.meta.id == meta.id } + result.value
                WriteResult.Saved(result.value)
            }
        }
}
