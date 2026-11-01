package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Reminder
import de.oswaldpitscheider.hivedirector.core.model.repository.ReminderRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ReminderInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory reminders with the validation of [ReminderInput]; an edit keeps the done state (RM-21). */
class FakeReminderRepository : ReminderRepository {
    val reminders = MutableStateFlow<List<Reminder>>(emptyList())

    override fun observeOpen(): Flow<List<Reminder>> = reminders.map { list -> list.filter { it.doneAt == null }.sortedBy { it.dueDate } }

    override fun observeDone(): Flow<List<Reminder>> =
        reminders.map { list -> list.filter { it.doneAt != null }.sortedByDescending { it.doneAt } }

    override fun observe(id: UUID): Flow<Reminder?> = reminders.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: ReminderInput): WriteResult<Reminder> = save(input.toEntity(testMeta()))

    override suspend fun update(id: UUID, input: ReminderInput): WriteResult<Reminder> {
        val existing = reminders.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), existing.doneAt))
    }

    override suspend fun setDone(id: UUID, done: Boolean): WriteResult<Reminder> {
        val existing = reminders.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(Validated.Valid(existing.copy(meta = existing.meta.touch(CHANGED_AT, TEST_DEVICE), doneAt = if (done) CHANGED_AT else null)))
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (reminders.value.none { it.meta.id == id }) return WriteResult.NotFound
        reminders.value = reminders.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun save(result: Validated<Reminder>): WriteResult<Reminder> = when (result) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            reminders.value = reminders.value.filterNot { it.meta.id == result.value.meta.id } + result.value
            WriteResult.Saved(result.value)
        }
    }
}
