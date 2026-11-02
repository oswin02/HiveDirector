package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory tasks with the validation of [TaskInput]; an edit keeps the done state (RM-21). */
class FakeTaskRepository : TaskRepository {
    val tasks = MutableStateFlow<List<Task>>(emptyList())

    override fun observeOpen(): Flow<List<Task>> = tasks.map { list -> list.filter { it.doneAt == null }.sortedBy { it.dueDate } }

    override fun observeDone(): Flow<List<Task>> =
        tasks.map { list -> list.filter { it.doneAt != null }.sortedByDescending { it.doneAt } }

    override fun observe(id: UUID): Flow<Task?> = tasks.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: TaskInput): WriteResult<Task> = save(input.toEntity(testMeta()))

    override suspend fun update(id: UUID, input: TaskInput): WriteResult<Task> {
        val existing = tasks.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), existing.doneAt))
    }

    override suspend fun setDone(id: UUID, done: Boolean): WriteResult<Task> {
        val existing = tasks.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(Validated.Valid(existing.copy(meta = existing.meta.touch(CHANGED_AT, TEST_DEVICE), doneAt = if (done) CHANGED_AT else null)))
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (tasks.value.none { it.meta.id == id }) return WriteResult.NotFound
        tasks.value = tasks.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(result: Validated<Task>): WriteResult<Task> = when (result) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            tasks.value = tasks.value.filterNot { it.meta.id == result.value.meta.id } + result.value
            WriteResult.Saved(result.value)
        }
    }
}
