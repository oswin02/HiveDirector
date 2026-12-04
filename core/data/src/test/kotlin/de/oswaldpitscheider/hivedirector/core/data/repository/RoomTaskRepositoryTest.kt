package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomTaskRepositoryTest : DatabaseTest() {

    private val tasks by lazy { RoomTaskRepository(db, clock, ids, devices) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }

    private val today = LocalDate.of(2026, 6, 15)

    private suspend fun create(title: String, due: LocalDate = today, colonyId: UUID? = null): Task =
        (tasks.create(TaskInput(colonyId, due, title)) as WriteResult.Saved).value

    @Test
    fun `RM-20 a task is saved with a title and a due date, colony optional`() = runTest {
        val colony = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value

        val general = create("Wachs kaufen")
        val forColony = create("Honigraum aufsetzen", colonyId = colony.meta.id)

        assertEquals(general, tasks.observe(general.meta.id).first())
        assertEquals(colony.meta.id, forColony.colonyId)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.TITLE_MISSING)), tasks.create(TaskInput(dueDate = today, title = " ")))
    }

    @Test
    fun `a task for an unknown or deleted colony is rejected`() = runTest {
        val colony = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value
        colonies.delete(colony.meta.id)

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)),
            tasks.create(TaskInput(colony.meta.id, today, "Füttern")),
        )
    }

    @Test
    fun `RM-21 a done task is listed separately and can be reopened`() = runTest {
        val notYet = create("Später", today.plusDays(5))
        val soon = create("Bald", today.plusDays(1))
        later()

        val done = (tasks.setDone(soon.meta.id, true) as WriteResult.Saved).value

        assertEquals(now, done.doneAt)
        assertEquals(2, done.meta.version)
        assertEquals(listOf("Später"), tasks.observeOpen().first().map { it.title })
        assertEquals(listOf("Bald"), tasks.observeDone().first().map { it.title })

        tasks.setDone(soon.meta.id, false)

        assertEquals(listOf("Bald", "Später"), tasks.observeOpen().first().map { it.title })
        assertEquals(emptyList<Task>(), tasks.observeDone().first())
        assertEquals(notYet, tasks.observe(notYet.meta.id).first())
    }

    @Test
    fun `RM-21 editing a done task keeps it done`() = runTest {
        val task = create("Füttern")
        val done = (tasks.setDone(task.meta.id, true) as WriteResult.Saved).value
        later()

        val edited = (tasks.update(task.meta.id, TaskInput(dueDate = today, title = "Füttern!")) as WriteResult.Saved).value

        assertEquals(done.doneAt, edited.doneAt)
        assertEquals(listOf("Füttern!"), tasks.observeDone().first().map { it.title })
    }

    @Test
    fun `open tasks are sorted by due date`() = runTest {
        create("C", today.plusDays(3))
        create("A", today.minusDays(2))
        create("B", today)

        assertEquals(listOf("A", "B", "C"), tasks.observeOpen().first().map { it.title })
    }

    @Test
    fun `an update increases the version and keeps the synced version`() = runTest {
        val task = create("Füttern")
        setSyncedVersion("task", task.meta.id, 1)
        later()

        val updated = (tasks.update(task.meta.id, TaskInput(dueDate = today.plusDays(2), title = "Füttern!")) as WriteResult.Saved).value

        assertEquals(2, updated.meta.version)
        assertEquals("Füttern!", updated.title)
        assertEquals("1", column("task", task.meta.id, "syncedVersion"))
    }

    @Test
    fun `a deleted task is hidden and can no longer be changed`() = runTest {
        val task = create("Füttern")

        assertEquals(WriteResult.Saved(Unit), tasks.delete(task.meta.id))

        assertNull(tasks.observe(task.meta.id).first())
        assertEquals(emptyList<Task>(), tasks.observeOpen().first())
        assertEquals(WriteResult.NotFound, tasks.setDone(task.meta.id, true))
        assertEquals(WriteResult.NotFound, tasks.delete(task.meta.id))
    }

    @Test
    fun `RS-09 editing or ticking off a task of a series keeps its series and step`() = runTest {
        val task = create("Anbrüter vorbereiten")
        val series = UUID(7, 7)
        db.openHelper.writableDatabase.execSQL("UPDATE task SET rearingSeriesId = '$series', rearingStep = 'STARTER_PREPARE' WHERE id = '${task.meta.id}'")
        later()

        val edited = (tasks.update(task.meta.id, TaskInput(dueDate = today.plusDays(1), title = "Anbrüter")) as WriteResult.Saved).value
        val done = (tasks.setDone(task.meta.id, true) as WriteResult.Saved).value

        assertEquals(series to de.oswaldpitscheider.hivedirector.core.model.RearingStep.STARTER_PREPARE, edited.rearingSeriesId to edited.rearingStep)
        assertEquals(series to de.oswaldpitscheider.hivedirector.core.model.RearingStep.STARTER_PREPARE, done.rearingSeriesId to done.rearingStep)
        assertEquals(edited.copy(meta = done.meta, doneAt = done.doneAt), done)
    }
}
