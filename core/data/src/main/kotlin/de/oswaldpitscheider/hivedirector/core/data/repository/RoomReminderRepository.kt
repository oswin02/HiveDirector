package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Reminder
import de.oswaldpitscheider.hivedirector.core.model.repository.ReminderRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ReminderInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

class RoomReminderRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : ReminderRepository {
    private val reminders = db.reminderDao()

    override fun observeOpen(): Flow<List<Reminder>> = reminders.observeOpen().map { rows -> rows.map { it.toDomain() } }

    override fun observeDone(): Flow<List<Reminder>> = reminders.observeDone().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<Reminder?> = reminders.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: ReminderInput): WriteResult<Reminder> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), previousColonyId = null).saveWith { reminders.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: ReminderInput): WriteResult<Reminder> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = reminders.findLive(id) ?: return@withTransaction WriteResult.NotFound
            // The done state is kept; it changes only through setDone (RM-21).
            validate(input, stamp.touch(row.meta.toDomain()), previousColonyId = row.colonyId, doneAt = row.doneAt)
                .saveWith { reminders.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun setDone(id: UUID, done: Boolean): WriteResult<Reminder> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = reminders.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val reminder = row.toDomain()
            if (done == (reminder.doneAt != null)) return@withTransaction WriteResult.Saved(reminder)
            val changed = reminder.copy(meta = stamp.touch(reminder.meta), doneAt = if (done) stamp.at else null) // RM-21
            reminders.update(changed.toEntity(row.meta.syncedVersion))
            WriteResult.Saved(changed)
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = reminders.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val reminder = row.toDomain()
            reminders.update(reminder.copy(meta = stamp.delete(reminder.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    /** A new or changed colony must be live; an unchanged one is not checked again. */
    private suspend fun validate(input: ReminderInput, meta: RecordMeta, previousColonyId: UUID?, doneAt: Instant? = null): Validated<Reminder> {
        val colonyId = input.colonyId
        val colonyMissing = colonyId != null && colonyId != previousColonyId && db.colonyDao().findLive(colonyId) == null
        return input.toEntity(meta, doneAt).withRules {
            if (colonyMissing) add(ValidationError.COLONY_NOT_FOUND)
        }
    }
}
