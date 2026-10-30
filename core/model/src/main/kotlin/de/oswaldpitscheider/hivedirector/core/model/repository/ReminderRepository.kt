package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.Reminder
import de.oswaldpitscheider.hivedirector.core.model.validation.ReminderInput
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** Reminders created by the user. Reads return live (not deleted) records only. */
interface ReminderRepository {
    /** Reminders not done yet, by due date. */
    fun observeOpen(): Flow<List<Reminder>>

    /** Done reminders, listed separately (RM-21), most recently done first. */
    fun observeDone(): Flow<List<Reminder>>

    fun observe(id: UUID): Flow<Reminder?>

    suspend fun create(input: ReminderInput): WriteResult<Reminder>

    suspend fun update(id: UUID, input: ReminderInput): WriteResult<Reminder>

    /** Marks the reminder as done now, or as not done again (RM-21). */
    suspend fun setDone(id: UUID, done: Boolean): WriteResult<Reminder>

    suspend fun delete(id: UUID): WriteResult<Unit>
}
