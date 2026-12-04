package de.oswaldpitscheider.hivedirector.core.data.repository

import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.calculation.PlannedStep
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingSchedule
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeriesAtStation
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.time.LocalDate
import java.util.UUID

/** A task of a series is invalid; ends the transaction so that nothing of the write stays (RS-06). */
internal class InvalidSeriesTask(val errors: Set<ValidationError>) : RuntimeException()

/** The texts and the person of the tasks a write makes, and its time. */
internal class TaskWrite(val texts: RearingTaskTexts, val personId: UUID?, val stamp: RecordStamp, val today: LocalDate)

/** RS-06, RS-07, RS-28: writes the tasks of rearing series. Called inside the transaction of the series or station. */
internal class RearingTaskWriter(private val db: HiveDirectorDatabase, private val ids: IdGenerator) {

    /** RS-23: the live station [id] names, or null. */
    suspend fun station(id: UUID?): MatingStation? = id?.let { db.matingStationDao().findLive(it) }?.toDomain()

    /** RS-06: an ordinary task (WA-03) for each planned step. */
    suspend fun create(series: RearingSeries, planned: List<PlannedStep>, write: TaskWrite) {
        for (step in planned) {
            val text = write.texts.of(step.step, series.name, step.visit)
            val input = TaskInput(colonyId = step.colonyId, dueDate = step.date, title = text.title, notes = text.notes, personId = write.personId)
            when (val task = input.toEntity(write.stamp.newMeta(ids)).keeping { it.copy(rearingSeriesId = series.meta.id, rearingStep = step.step) }) {
                is Validated.Invalid -> throw InvalidSeriesTask(task.errors)
                is Validated.Valid -> db.taskDao().insert(task.value.toEntity(syncedVersion = null))
            }
        }
    }

    /** RS-07, RS-28: brings the tasks of a series in line after it or its station changed; returns how many changed. */
    suspend fun change(before: SeriesAtStation, after: SeriesAtStation, write: TaskWrite): Int {
        val rows = db.rearingDao().findTasks(after.series.meta.id)
        val synced = rows.associate { it.meta.id to it.meta.syncedVersion }
        val changes = RearingSchedule.changes(before, after, rows.map { it.toDomain() }, write.today, write.texts)
        val written = changes.updated.map { it.copy(meta = write.stamp.touch(it.meta)) } + changes.deleted.map { it.copy(meta = write.stamp.delete(it.meta)) }
        for (task in written) db.taskDao().update(task.toEntity(synced[task.meta.id]))
        create(after.series, changes.created, write)
        return changes.count
    }
}
