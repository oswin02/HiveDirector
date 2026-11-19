package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.repository.KoerungRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.KoerungResultInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory Körung results with the rules of the input; "today" is [TODAY]. Queens are not checked. */
class FakeKoerungRepository : KoerungRepository {
    val results = MutableStateFlow<List<KoerungResult>>(emptyList())

    override fun observeAll(): Flow<List<KoerungResult>> = results.map { list -> list.sortedByDescending { it.date } }

    override fun observe(id: UUID): Flow<KoerungResult?> = results.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: KoerungResultInput): WriteResult<KoerungResult> = when (val result = input.toEntity(testMeta(), TODAY)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            results.value = results.value + result.value
            WriteResult.Saved(result.value)
        }
    }

    override suspend fun update(id: UUID, input: KoerungResultInput): WriteResult<KoerungResult> {
        val existing = results.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.copy(queenId = existing.queenId).toEntity(existing.meta, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                results.value = results.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (results.value.none { it.meta.id == id }) return WriteResult.NotFound
        results.value = results.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
