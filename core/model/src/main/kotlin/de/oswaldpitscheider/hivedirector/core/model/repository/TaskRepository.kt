package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Reminders created by the user. Reads return live (not deleted) records only. */
interface TaskRepository {
    /** Reminders not done yet, by due date. */
    fun observeOpen(): Flow<List<Task>>

    /** Done tasks, listed separately (RM-21), most recently done first. */
    fun observeDone(): Flow<List<Task>>

    fun observe(id: UUID): Flow<Task?>

    suspend fun create(input: TaskInput): WriteResult<Task>

    suspend fun update(id: UUID, input: TaskInput): WriteResult<Task>

    /** Marks the task as done now, or as not done again (RM-21). */
    suspend fun setDone(id: UUID, done: Boolean): WriteResult<Task>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
