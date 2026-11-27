package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.repository.FeedingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.FeedingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * In-memory feedings with the validation of [FeedingInput]. Today is [TODAY]. The hive is not determined (FD-05 is
 * tested against the Room repository); the follow-up tasks of saved records are kept in [followUps].
 */
class FakeFeedingRepository : FeedingRepository {
    val feedings = MutableStateFlow<List<Feeding>>(emptyList())

    /** FD-06: the tasks created with a feeding, in order. */
    val followUps = mutableListOf<TaskInput>()

    override fun observeOfColony(colonyId: UUID): Flow<List<Feeding>> =
        feedings.map { list -> list.filter { it.colonyId == colonyId }.sortedByDescending { it.date } }

    override fun observe(id: UUID): Flow<Feeding?> = feedings.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: FeedingInput, followUp: TaskInput?): WriteResult<Feeding> =
        when (val result = input.toEntity(testMeta(), TODAY, hiveId = null)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                feedings.value = feedings.value + result.value
                followUp?.let(followUps::add)
                WriteResult.Saved(result.value)
            }
        }

    override suspend fun update(id: UUID, input: FeedingInput): WriteResult<Feeding> {
        val existing = feedings.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.copy(colonyId = existing.colonyId).toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), TODAY, existing.hiveId)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                feedings.value = feedings.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (feedings.value.none { it.meta.id == id }) return WriteResult.NotFound
        feedings.value = feedings.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }
}
