package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.repository.CombChangeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CombChangeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * In-memory combs and boxes with the validation of [CombChangeInput]. Today is [TODAY]. The hive is not determined (CB-03 is
 * tested against the Room repository); the follow-up tasks of saved records are kept in [followUps].
 */
class FakeCombChangeRepository : CombChangeRepository {
    val changes = MutableStateFlow<List<CombChange>>(emptyList())

    /** CB-04: the tasks created with a record, in order. */
    val followUps = mutableListOf<TaskInput>()

    override fun observeOfColony(colonyId: UUID): Flow<List<CombChange>> =
        changes.map { list -> list.filter { it.colonyId == colonyId }.sortedByDescending { it.date } }

    override fun observe(id: UUID): Flow<CombChange?> = changes.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: CombChangeInput, followUp: TaskInput?): WriteResult<CombChange> =
        when (val result = input.toEntity(testMeta(), TODAY, hiveId = null)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                changes.value = changes.value + result.value
                followUp?.let(followUps::add)
                WriteResult.Saved(result.value)
            }
        }

    override suspend fun update(id: UUID, input: CombChangeInput): WriteResult<CombChange> {
        val existing = changes.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.copy(colonyId = existing.colonyId).toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), TODAY, existing.hiveId)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                changes.value = changes.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (changes.value.none { it.meta.id == id }) return WriteResult.NotFound
        changes.value = changes.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
