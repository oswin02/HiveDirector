package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomTaskRepository
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The cases every [TaskRepository] must pass, the fake as well as Room (ADR 0120). The day is [TODAY]. */
abstract class TaskContract {
    protected abstract fun repository(): TaskRepository

    /** A colony a task can be for. */
    protected abstract suspend fun newColony(): UUID

    private val tasks by lazy { repository() }

    private suspend fun create(title: String, due: LocalDate = TODAY, colonyId: UUID? = null): Task =
        (tasks.create(TaskInput(colonyId, due, title)) as WriteResult.Saved).value

    private suspend fun open() = tasks.observeOpen().first().map { it.title }

    private suspend fun done() = tasks.observeDone().first().map { it.title }

    @Test
    fun `RM-20 a task is saved with a title and a due date, colony optional`() = runTest {
        val colony = newColony()

        val general = create("Wachs kaufen")
        val forColony = create("Honigraum aufsetzen", colonyId = colony)

        assertEquals(general, tasks.observe(general.meta.id).first())
        assertEquals(colony, forColony.colonyId)
        assertNull(general.doneAt)
    }

    @Test
    fun `RM-20 a blank title is rejected and nothing is saved`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.TITLE_MISSING)), tasks.create(TaskInput(dueDate = TODAY, title = " ")))
        assertEquals(emptyList<String>(), open())
    }

    @Test
    fun `WA-03 a task has only one subject`() = runTest {
        val result = tasks.create(TaskInput(colonyId = UUID(1, 1), apiaryId = UUID(2, 2), dueDate = TODAY, title = "Füttern"))

        // Room also reports the unknown colony and apiary, which a fake cannot know.
        assertTrue(ValidationError.TOO_MANY_SUBJECTS in (result as WriteResult.Rejected).errors)
    }

    @Test
    fun `RM-21 a done task is listed separately and can be reopened`() = runTest {
        create("Später", TODAY.plusDays(5))
        val soon = create("Bald", TODAY.plusDays(1))

        val doneTask = (tasks.setDone(soon.meta.id, true) as WriteResult.Saved).value

        assertNotNull(doneTask.doneAt)
        assertEquals(listOf("Später"), open())
        assertEquals(listOf("Bald"), done())

        val reopened = (tasks.setDone(soon.meta.id, false) as WriteResult.Saved).value

        assertNull(reopened.doneAt)
        assertEquals(listOf("Bald", "Später"), open())
        assertEquals(emptyList<String>(), done())
    }

    @Test
    fun `RM-21 editing a done task keeps it done`() = runTest {
        val task = create("Füttern")
        val finished = (tasks.setDone(task.meta.id, true) as WriteResult.Saved).value

        val edited = (tasks.update(task.meta.id, TaskInput(dueDate = TODAY, title = "Füttern!")) as WriteResult.Saved).value

        assertEquals(finished.doneAt, edited.doneAt)
        assertEquals(listOf("Füttern!"), done())
        assertEquals(emptyList<String>(), open())
    }

    @Test
    fun `RM-20 an invalid update is rejected and the task stays as it was`() = runTest {
        val task = create("Füttern")

        assertEquals(WriteResult.Rejected(setOf(ValidationError.TITLE_MISSING)), tasks.update(task.meta.id, TaskInput(dueDate = TODAY, title = "")))
        assertEquals("Füttern", tasks.observe(task.meta.id).first()!!.title)
    }

    @Test
    fun `RM-20 an update changes the fields and keeps the id`() = runTest {
        val task = create("Füttern")

        val updated = (tasks.update(task.meta.id, TaskInput(dueDate = TODAY.plusDays(2), title = "Füttern!", notes = "Sirup")) as WriteResult.Saved).value

        assertEquals(task.meta.id, updated.meta.id)
        assertEquals(TODAY.plusDays(2), updated.dueDate)
        assertEquals("Sirup", updated.notes)
        assertEquals(updated, tasks.observe(task.meta.id).first())
    }

    @Test
    fun `open tasks are sorted by due date`() = runTest {
        create("C", TODAY.plusDays(3))
        create("A", TODAY.minusDays(2))
        create("B", TODAY)

        assertEquals(listOf("A", "B", "C"), open())
    }

    @Test
    fun `a deleted task is hidden and can no longer be changed`() = runTest {
        val task = create("Füttern")

        assertEquals(WriteResult.Saved(Unit), tasks.delete(task.meta.id))

        assertNull(tasks.observe(task.meta.id).first())
        assertEquals(emptyList<String>(), open())
        assertEquals(WriteResult.NotFound, tasks.setDone(task.meta.id, true))
        assertEquals(WriteResult.NotFound, tasks.delete(task.meta.id))
        assertEquals(WriteResult.NotFound, tasks.update(task.meta.id, TaskInput(dueDate = TODAY, title = "X")))
    }
}

class FakeTaskContractTest : TaskContract() {
    override fun repository(): TaskRepository = FakeTaskRepository()

    // The fake does not check that the colony exists; that rule stays in the Room test.
    override suspend fun newColony(): UUID = UUID.randomUUID()
}

@RunWith(AndroidJUnit4::class)
class RoomTaskContractTest : TaskContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): TaskRepository = RoomTaskRepository(env.db, env.clock, env.ids, env.devices)

    override suspend fun newColony(): UUID =
        (RoomColonyRepository(env.db, env.clock, env.ids, env.devices) { env.zone }.create(ColonyInput("Linde")) as WriteResult.Saved).value.meta.id
}
