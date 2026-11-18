package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.repository.VarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.NeedleTestInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SugarTestInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory Varroa tests with the rules of the inputs; "today" is [TODAY]. Colonies are not checked. */
class FakeVarroaTestRepository : VarroaTestRepository {
    val needleTests = MutableStateFlow<List<NeedleTest>>(emptyList())
    val sugarTests = MutableStateFlow<List<SugarTest>>(emptyList())

    override fun observeNeedleTests(): Flow<List<NeedleTest>> = needleTests.map { list -> list.sortedByDescending { it.date } }

    override fun observeSugarTests(): Flow<List<SugarTest>> = sugarTests.map { list -> list.sortedByDescending { it.date } }

    override fun observeNeedleTest(id: UUID): Flow<NeedleTest?> = needleTests.map { list -> list.find { it.meta.id == id } }

    override fun observeSugarTest(id: UUID): Flow<SugarTest?> = sugarTests.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: NeedleTestInput): WriteResult<NeedleTest> = when (val result = input.toEntity(testMeta(), TODAY)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            needleTests.value = needleTests.value + result.value
            WriteResult.Saved(result.value)
        }
    }

    override suspend fun create(input: SugarTestInput): WriteResult<SugarTest> = when (val result = input.toEntity(testMeta(), TODAY)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            sugarTests.value = sugarTests.value + result.value
            WriteResult.Saved(result.value)
        }
    }

    override suspend fun update(id: UUID, input: NeedleTestInput): WriteResult<NeedleTest> {
        val existing = needleTests.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.copy(colonyId = existing.colonyId).toEntity(existing.meta, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                needleTests.value = needleTests.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun update(id: UUID, input: SugarTestInput): WriteResult<SugarTest> {
        val existing = sugarTests.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.copy(colonyId = existing.colonyId).toEntity(existing.meta, TODAY)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                sugarTests.value = sugarTests.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun deleteNeedleTest(id: UUID): WriteResult<Unit> {
        if (needleTests.value.none { it.meta.id == id }) return WriteResult.NotFound
        needleTests.value = needleTests.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    override suspend fun deleteSugarTest(id: UUID): WriteResult<Unit> {
        if (sugarTests.value.none { it.meta.id == id }) return WriteResult.NotFound
        sugarTests.value = sugarTests.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
