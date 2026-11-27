package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.CalendarEventRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CalendarEventInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

/** CA-01 to CA-03: the events of the operation. */
class RoomCalendarEventRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : CalendarEventRepository {
    private val events = db.calendarEventDao()

    override fun observeAll(): Flow<List<CalendarEvent>> = events.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<CalendarEvent?> = events.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: CalendarEventInput): WriteResult<CalendarEvent> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), previousColonyId = null).saveWith { events.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: CalendarEventInput): WriteResult<CalendarEvent> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = events.findLive(id) ?: return@withTransaction WriteResult.NotFound
            validate(input, stamp.touch(row.meta.toDomain()), previousColonyId = row.colonyId).saveWith { events.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = events.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val event = row.toDomain()
            events.update(event.copy(meta = stamp.delete(event.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    /** A new or changed colony must be live; an unchanged one is not checked again. */
    private suspend fun validate(input: CalendarEventInput, meta: RecordMeta, previousColonyId: UUID?): Validated<CalendarEvent> {
        val colonyId = input.colonyId
        val colonyMissing = colonyId != null && colonyId != previousColonyId && db.colonyDao().findLive(colonyId) == null
        return input.toEntity(meta).withRules {
            if (colonyMissing) add(ValidationError.COLONY_NOT_FOUND)
        }
    }
}
