package de.oswaldpitscheider.hivedirector.core.data.contract

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomRearingRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomTaskRepository
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingSeriesRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskText
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingCountsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingSeriesInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingRepository
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The cases every [RearingRepository] must pass, the fake as well as Room (ADR 0120): series, their tasks and mating nucs.
 * The rules about colonies, queens and hives of a nuc belong to Room and stay in its test. The day is [TODAY].
 */
abstract class RearingContract {
    protected abstract fun repository(): RearingRepository

    /** Marks a task of a series done, as the task list does (RM-21). */
    protected abstract suspend fun markDone(task: Task)

    private val rearing by lazy { repository() }

    private val graft = TODAY.plusDays(5)
    private val person = UUID(0, 0xaa)
    private val texts = RearingTaskTexts { step, series, visit ->
        RearingTaskText("${step.code} $series", visit?.let { "visit ${it.hours.size} ${it.meetingPoint}" } ?: "notes ${step.code}")
    }

    private suspend fun made(input: RearingSeriesInput): RearingSeries =
        (rearing.create(RearingSeriesRequest(input, texts, person)) as WriteResult.Saved).value

    private suspend fun change(id: UUID, input: RearingSeriesInput) = rearing.update(id, RearingSeriesRequest(input, texts, person))

    private suspend fun tasksOf(series: RearingSeries) = rearing.observeTasks(series.meta.id).first()

    private suspend fun nucs(series: RearingSeries) = rearing.observeCells(series.meta.id).first()

    private fun errorsOf(result: WriteResult<*>) = (result as WriteResult.Rejected).errors

    @Test
    fun `RS-06 saving makes the series and a task for each step switched on, by date`() = runTest {
        val series = made(RearingSeriesInput(name = " 2026-1 ", graftDate = graft))

        assertEquals("2026-1", series.name)
        assertEquals(listOf(series), rearing.observeSeries().first())
        assertEquals(series, rearing.observeSeries(series.meta.id).first())
        val made = tasksOf(series)
        assertEquals(listOf(-1L, 0L, 1L, 5L, 10L, 12L, 28L), made.map { java.time.temporal.ChronoUnit.DAYS.between(graft, it.dueDate) })
        val first = made.first()
        assertEquals("STARTER_PREPARE 2026-1", first.title)
        assertEquals("notes STARTER_PREPARE", first.notes)
        assertEquals(person, first.personId)
        assertEquals(RearingStep.STARTER_PREPARE, first.rearingStep)
        assertNull(first.doneAt)
    }

    @Test
    fun `RS-06 a series without a name is rejected and nothing is saved`() = runTest {
        val result = rearing.create(RearingSeriesRequest(RearingSeriesInput(name = " ", graftDate = graft), texts, person))

        assertTrue(result is WriteResult.Rejected)
        assertEquals(emptyList<RearingSeries>(), rearing.observeSeries().first())
    }

    @Test
    fun `RS-03 the series are listed newest day of grafting first`() = runTest {
        val older = made(RearingSeriesInput("2026-1", graft.minusDays(20)))
        val newer = made(RearingSeriesInput("2026-2", graft))

        assertEquals(listOf(newer, older), rearing.observeSeries().first())
    }

    @Test
    fun `RS-07 moving the day of grafting moves the open tasks, done ones keep their date`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft))
        markDone(tasksOf(series).single { it.rearingStep == RearingStep.GRAFT })

        val update = (change(series.meta.id, RearingSeriesInput("2026-1", graft.plusDays(3))) as WriteResult.Saved).value

        assertEquals(6, update.changedTasks)
        assertEquals(graft.plusDays(3), update.series.graftDate)
        val after = tasksOf(series)
        assertEquals(graft, after.single { it.rearingStep == RearingStep.GRAFT }.dueDate)
        assertEquals(graft.plusDays(8), after.single { it.rearingStep == RearingStep.CAPPING }.dueDate)
    }

    @Test
    fun `RS-07 an unknown series cannot be changed, cancelled or deleted`() = runTest {
        assertEquals(WriteResult.NotFound, change(UUID(9, 9), RearingSeriesInput("2026-1", graft)))
        assertEquals(WriteResult.NotFound, rearing.cancel(UUID(9, 9), TODAY))
        assertEquals(WriteResult.NotFound, rearing.delete(UUID(9, 9)))
        assertEquals(WriteResult.NotFound, rearing.addCells(UUID(9, 9), RearingNucsInput(labels = listOf("1"))))
    }

    @Test
    fun `RS-08 cancelling deletes the open tasks, the series and done tasks stay`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft, grafted = 20))
        val done = tasksOf(series).first()
        markDone(done)

        assertEquals(setOf(ValidationError.DATE_IN_FUTURE), errorsOf(rearing.cancel(series.meta.id, TODAY.plusDays(1))))
        val cancelled = (rearing.cancel(series.meta.id, TODAY) as WriteResult.Saved).value

        assertEquals(TODAY, cancelled.cancelledDate)
        assertEquals(20, cancelled.grafted)
        assertEquals(listOf(done.meta.id), tasksOf(series).map { it.meta.id })
    }

    @Test
    fun `RS-08 deleting deletes the open tasks and the mating nucs, done tasks stay`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft))
        val done = tasksOf(series).first()
        markDone(done)
        rearing.addCells(series.meta.id, RearingNucsInput(labels = listOf("K-1")))

        assertEquals(WriteResult.Saved(Unit), rearing.delete(series.meta.id))

        assertEquals(emptyList<RearingSeries>(), rearing.observeSeries().first())
        assertEquals(listOf(done.meta.id), tasksOf(series).map { it.meta.id })
        assertEquals(emptyList<RearingCell>(), nucs(series))
        assertEquals(WriteResult.NotFound, rearing.delete(series.meta.id))
    }

    @Test
    fun `RS-12 an edit saves the counts, and lowering the grafted larvae below them is rejected`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft, grafted = 20))
        val counts = RearingCountsInput(accepted = 15, capped = 12, hatched = 10, laying = 8)

        change(series.meta.id, RearingSeriesInput("2026-1", graft, grafted = 20, counts = counts))
        val lowered = change(series.meta.id, RearingSeriesInput("2026-1", graft, grafted = 14))

        assertEquals(setOf(ValidationError.REARING_ACCEPTED_OUT_OF_RANGE), errorsOf(lowered))
        val saved = checkNotNull(rearing.observeSeries(series.meta.id).first())
        assertEquals(listOf(20, 15, 12, 10, 8), listOf(saved.grafted, saved.accepted, saved.capped, saved.hatched, saved.laying))
    }

    @Test
    fun `RS-14 mating nucs are saved at once with the same day, in the order they were added`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft))

        rearing.addCells(series.meta.id, RearingNucsInput(labels = listOf("7", "8"), givenDate = TODAY))

        assertEquals(listOf("7", "8"), nucs(series).map { it.label })
        assertEquals(listOf<LocalDate?>(TODAY, TODAY), nucs(series).map { it.givenDate })
        assertEquals(nucs(series), rearing.observeAllCells().first())
    }

    @Test
    fun `RS-14 each number once per series and a day in the future is rejected, all or none`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft))
        val other = made(RearingSeriesInput("2026-2", graft))

        assertEquals(setOf(ValidationError.DATE_IN_FUTURE), errorsOf(rearing.addCells(series.meta.id, RearingNucsInput(labels = listOf("1"), givenDate = TODAY.plusDays(1)))))
        assertEquals(emptyList<RearingCell>(), nucs(series))

        rearing.addCells(series.meta.id, RearingNucsInput(labels = listOf("7")))
        assertEquals(setOf(ValidationError.REARING_NUC_NUMBER_USED), errorsOf(rearing.addCells(series.meta.id, RearingNucsInput(labels = listOf("7")))))
        assertEquals(1, nucs(series).size)
        // Another round in the same nuc is an entry of another series.
        rearing.addCells(other.meta.id, RearingNucsInput(labels = listOf("7")))
        assertEquals(1, nucs(other).size)
    }

    @Test
    fun `RS-14 a mating nuc gets its outcome and is removed again`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft))
        rearing.addCells(series.meta.id, RearingNucsInput(labels = listOf("7", "8")))
        val (first, second) = nucs(series)

        rearing.updateCell(first.meta.id, RearingNucInput(label = "7", givenDate = TODAY, outcome = RearingOutcome.LAYING))
        assertEquals(setOf(ValidationError.REARING_NUC_NUMBER_USED), errorsOf(rearing.updateCell(first.meta.id, RearingNucInput(label = "8"))))
        assertEquals(WriteResult.Saved(Unit), rearing.deleteCell(second.meta.id))

        val kept = nucs(series).single()
        assertEquals(listOf<Any?>("7", TODAY, RearingOutcome.LAYING), listOf(kept.label, kept.givenDate, kept.outcome))
        assertEquals(WriteResult.NotFound, rearing.deleteCell(second.meta.id))
        assertEquals(WriteResult.NotFound, rearing.updateCell(second.meta.id, RearingNucInput(label = "9")))
    }

    @Test
    fun `RS-16 a series with mating nucs keeps no typed laying number`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft, grafted = 10))
        change(series.meta.id, RearingSeriesInput("2026-1", graft, grafted = 10, counts = RearingCountsInput(hatched = 2, laying = 2)))

        rearing.addCells(series.meta.id, RearingNucsInput(labels = listOf("7")))
        assertNull(rearing.observeSeries(series.meta.id).first()?.laying)

        // A typed number is ignored, also one above the hatched queens.
        change(series.meta.id, RearingSeriesInput("2026-1", graft, grafted = 10, counts = RearingCountsInput(hatched = 2, laying = 5)))
        val saved = rearing.observeSeries(series.meta.id).first()
        assertEquals(listOf(2, null), listOf(saved?.hatched, saved?.laying))
    }
}

class FakeRearingContractTest : RearingContract() {
    private val fake = FakeRearingRepository()

    override fun repository(): RearingRepository = fake

    override suspend fun markDone(task: Task) {
        fake.tasks.value = fake.tasks.value.map { if (it.meta.id == task.meta.id) it.copy(doneAt = TODAY.atTime(10, 0).toInstant(ZoneOffset.UTC)) else it }
    }
}

@RunWith(AndroidJUnit4::class)
class RoomRearingContractTest : RearingContract() {
    private lateinit var env: ContractDatabase

    @Before
    fun open() {
        env = ContractDatabase()
    }

    @After
    fun close() = env.close()

    override fun repository(): RearingRepository = RoomRearingRepository(env.db, env.clock, env.ids, env.devices) { env.zone }

    override suspend fun markDone(task: Task) {
        RoomTaskRepository(env.db, env.clock, env.ids, env.devices).setDone(task.meta.id, true)
    }
}
