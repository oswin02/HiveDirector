package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.sync.LocalRecords
import de.oswaldpitscheider.hivedirector.core.data.sync.RoomSyncStore
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingSeriesRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskText
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingCountsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingSeriesInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucsInput
import org.junit.Assert.assertTrue
import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

/** The records of queen rearing as the screens read them; they arrive here through the sync store. */
@RunWith(AndroidJUnit4::class)
class RoomRearingRepositoryTest : DatabaseTest() {

    private val rearing by lazy { RoomRearingRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val tasks by lazy { RoomTaskRepository(db, clock, ids, devices) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val texts = RearingTaskTexts { step, series, visit ->
        RearingTaskText("${step.code} $series", visit?.let { "visit ${it.hours.size} ${it.meetingPoint}" } ?: "notes ${step.code}")
    }
    private val today = LocalDate.of(2026, 6, 15)
    private val graft = LocalDate.of(2026, 6, 20)
    private val person = UUID.fromString("00000000-0000-0000-0000-0000000000aa")

    private suspend fun colony(name: String): UUID = (colonies.create(ColonyInput(name)) as WriteResult.Saved).value.meta.id

    private suspend fun made(input: RearingSeriesInput): RearingSeries =
        (rearing.create(RearingSeriesRequest(input, texts, person)) as WriteResult.Saved).value

    private suspend fun change(id: UUID, input: RearingSeriesInput) = rearing.update(id, RearingSeriesRequest(input, texts, person))

    private suspend fun tasksOf(series: RearingSeries) = rearing.observeTasks(series.meta.id).first()
    private val stations by lazy { RoomMatingStationRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private fun meta(deletedAt: Instant? = null) = RecordMeta(ids.newId(), 1, now, device, deletedAt)

    private suspend fun stored(vararg records: SyncedRecord) =
        RoomSyncStore(db).save(records.map { SyncItem.Live(it) }, LocalRecords.NONE, purgeBefore = Instant.EPOCH)

    @Test
    fun `RS-03 live series newest day of grafting first, a deleted one is gone`() = runTest {
        val older = RearingSeries(meta(), "2027-1", LocalDate.of(2027, 5, 20))
        val newer = RearingSeries(meta(), "2027-2", LocalDate.of(2027, 6, 10))
        val deleted = RearingSeries(meta(deletedAt = now), "2027-3", LocalDate.of(2027, 7, 1))
        stored(older, newer, deleted)

        assertEquals(listOf(newer, older), rearing.observeSeries().first())
        assertEquals(older, rearing.observeSeries(older.meta.id).first())
        assertNull(rearing.observeSeries(deleted.meta.id).first())
    }

    @Test
    fun `RS-08 RS-21 the mating nucs of a series are shown while the series is live, a deleted nuc is gone`() = runTest {
        val series = RearingSeries(meta(), "2027-1", LocalDate.of(2027, 5, 20))
        val gone = RearingSeries(meta(deletedAt = now), "2027-0", LocalDate.of(2027, 5, 1))
        val nuc = RearingCell(meta(), series.meta.id, label = "K-1")
        val deletedNuc = RearingCell(meta(deletedAt = now), series.meta.id, label = "K-2")
        val orphan = RearingCell(meta(), gone.meta.id, label = "K-3")
        stored(series, gone, nuc, deletedNuc, orphan)

        assertEquals(listOf(nuc), rearing.observeCells(series.meta.id).first())
        assertEquals(emptyList<RearingCell>(), rearing.observeCells(gone.meta.id).first())
        assertEquals(listOf(nuc), rearing.observeAllCells().first())
    }

    @Test
    fun `RS-04 the live tasks of a series by date`() = runTest {
        val series = RearingSeries(meta(), "2027-1", LocalDate.of(2027, 5, 20))
        val graft = Task(meta(), null, LocalDate.of(2027, 5, 20), "Umlarven", rearingSeriesId = series.meta.id, rearingStep = RearingStep.GRAFT)
        val prepare = Task(meta(), null, LocalDate.of(2027, 5, 19), "Anbrüter", rearingSeriesId = series.meta.id, rearingStep = RearingStep.STARTER_PREPARE)
        val other = Task(meta(), null, LocalDate.of(2027, 5, 18), "Mähen")
        val deleted = Task(meta(deletedAt = now), null, LocalDate.of(2027, 5, 21), "Zählen", rearingSeriesId = series.meta.id, rearingStep = RearingStep.ACCEPTANCE)
        stored(series, graft, prepare, other, deleted)

        assertEquals(listOf(prepare, graft), rearing.observeTasks(series.meta.id).first())
    }

    @Test
    fun `RS-23 live mating stations by name`() = runTest {
        val b = MatingStation(meta(), "Kaltenbrunn")
        val a = MatingStation(meta(), "Albions")
        val deleted = MatingStation(meta(deletedAt = now), "Alt")
        stored(b, a, deleted)

        assertEquals(listOf(a, b), stations.observeAll().first())
        assertEquals(b, stations.observe(b.meta.id).first())
        assertNull(stations.observe(deleted.meta.id).first())
    }

    @Test
    fun `RS-06 saving makes the series and an ordinary task for each step switched on`() = runTest {
        val starter = colony("Anbrueter")
        val finisher = colony("Pflege")

        val series = made(RearingSeriesInput(name = " 2026-1 ", graftDate = graft, starterColonyId = starter, finisherColonyId = finisher))

        assertEquals(listOf(series), rearing.observeSeries().first())
        val made = tasksOf(series)
        assertEquals(
            listOf("2026-06-19", "2026-06-20", "2026-06-21", "2026-06-25", "2026-06-30", "2026-07-02", "2026-07-18"),
            made.map { it.dueDate.toString() }.filter { it >= "2026-06-19" },
        )
        // RS-06: the finisher is prepared on 11 June, before today: no task.
        assertEquals(7, made.size)
        val first = made.first()
        assertEquals("STARTER_PREPARE 2026-1", first.title)
        assertEquals("notes STARTER_PREPARE", first.notes)
        assertEquals(person, first.personId)
        assertEquals(starter, first.colonyId)
        assertEquals(RearingStep.STARTER_PREPARE, first.rearingStep)
        assertNull(first.doneAt)
        assertNull(made.single { it.rearingStep == RearingStep.EMERGENCE }.colonyId)
        // RS-09: they are tasks like any other.
        assertEquals(made.map { it.meta.id }.toSet(), tasks.observeOpen().first().map { it.meta.id }.toSet())
    }

    @Test
    fun `RS-06 the series and its tasks are saved in one transaction`() = runTest {
        val failing = RearingTaskTexts { step, _, _ -> RearingTaskText(if (step == RearingStep.LAYING) " " else step.code, "") }

        val result = rearing.create(RearingSeriesRequest(RearingSeriesInput("2026-1", graft), failing, null))

        assertTrue(result is WriteResult.Rejected)
        assertEquals(emptyList<RearingSeries>(), rearing.observeSeries().first())
        assertEquals(emptyList<Task>(), tasks.observeOpen().first())
    }

    @Test
    fun `RS-01 a newly chosen starter or finisher is an active colony, the breeder queen exists`() = runTest {
        val dead = colony("Weg")
        colonies.update(dead, ColonyInput("Weg", status = ColonyStatus.DEAD))

        val result = rearing.create(
            RearingSeriesRequest(RearingSeriesInput("2026-1", graft, breederQueenId = UUID(9, 9), starterColonyId = dead, finisherColonyId = UUID(9, 8)), texts, null),
        )

        assertEquals(
            setOf(ValidationError.REARING_STARTER_NOT_ACTIVE, ValidationError.REARING_FINISHER_NOT_ACTIVE, ValidationError.QUEEN_NOT_FOUND),
            (result as WriteResult.Rejected).errors,
        )
    }

    @Test
    fun `RS-07 moving the day of grafting moves the open tasks, done ones keep their date, and the number is said`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft))
        val done = tasksOf(series).single { it.rearingStep == RearingStep.GRAFT }
        tasks.setDone(done.meta.id, true)
        later()

        val result = change(series.meta.id, RearingSeriesInput("2026-1", graft.plusDays(3)))

        val update = (result as WriteResult.Saved).value
        assertEquals(6, update.changedTasks)
        assertEquals(graft.plusDays(3), update.series.graftDate)
        val after = tasksOf(series)
        assertEquals(graft, after.single { it.rearingStep == RearingStep.GRAFT }.dueDate)
        assertEquals(graft.plusDays(8), after.single { it.rearingStep == RearingStep.CAPPING }.dueDate)
    }

    @Test
    fun `RS-07 a new starter takes over the open tasks of its steps`() = runTest {
        val old = colony("Alt")
        val new = colony("Neu")
        val series = made(RearingSeriesInput("2026-1", graft, starterColonyId = old, finisherColonyId = old))
        later()

        val update = (change(series.meta.id, RearingSeriesInput("2026-1", graft, starterColonyId = new, finisherColonyId = old)) as WriteResult.Saved).value

        assertEquals(3, update.changedTasks)
        val after = tasksOf(series).filter { it.colonyId == new }.map { it.rearingStep }
        assertEquals(listOf(RearingStep.STARTER_PREPARE, RearingStep.GRAFT, RearingStep.ACCEPTANCE), after)
    }

    @Test
    fun `RS-05 RS-07 an edit keeps the steps, the counts and the station, and an inactive colony kept from before`() = runTest {
        val starter = colony("Anbrueter")
        val station = UUID(5, 5)
        val saved = RearingSeries(
            meta(), "2026-1", graft, starterColonyId = starter, grafted = 20, accepted = 15, matingStationId = station,
            matingStationName = "Albions", droneColony = "B 7",
            steps = RearingStep.table().map { it.copy(on = true) },
        )
        stored(saved)
        colonies.update(starter, ColonyInput("Anbrueter", status = ColonyStatus.DEAD))

        // RS-27: the form sends the station the series names.
        val input = RearingSeriesInput("Neu", graft, starterColonyId = starter, grafted = 22, matingStationId = station)
        val update = (change(saved.meta.id, input) as WriteResult.Saved).value

        assertEquals(0, update.changedTasks)
        assertEquals(saved.copy(meta = update.series.meta, name = "Neu", grafted = 22), update.series)
    }

    @Test
    fun `RS-08 cancelling deletes the open tasks, the series and done tasks stay`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft, grafted = 20))
        val done = tasksOf(series).first()
        tasks.setDone(done.meta.id, true)

        assertEquals(setOf(ValidationError.DATE_IN_FUTURE), (rearing.cancel(series.meta.id, today.plusDays(1)) as WriteResult.Rejected).errors)
        val cancelled = (rearing.cancel(series.meta.id, today) as WriteResult.Saved).value

        assertEquals(today, cancelled.cancelledDate)
        assertEquals(20, cancelled.grafted)
        assertEquals(listOf(done.meta.id), tasksOf(series).map { it.meta.id })
    }

    @Test
    fun `RS-08 deleting deletes the open tasks and the mating nucs, done tasks stay`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft))
        val done = tasksOf(series).first()
        tasks.setDone(done.meta.id, true)
        val nuc = RearingCell(meta(), series.meta.id, label = "K-1")
        stored(nuc)

        rearing.delete(series.meta.id)

        assertEquals(emptyList<RearingSeries>(), rearing.observeSeries().first())
        assertEquals(listOf(done.meta.id), tasksOf(series).map { it.meta.id })
        assertEquals(emptyList<Task>(), tasks.observeOpen().first())
        assertEquals(now.toEpochMilli().toString(), column("rearing_cell", nuc.meta.id, "deletedAt"))
        assertEquals(WriteResult.NotFound, rearing.delete(series.meta.id))
    }

    @Test
    fun `RS-12 an edit saves the counts, and lowering the grafted larvae below them is rejected`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft, grafted = 20))
        later()
        val counts = RearingCountsInput(accepted = 15, capped = 12, hatched = 10, laying = 8)

        change(series.meta.id, RearingSeriesInput("2026-1", graft, grafted = 20, counts = counts))
        val lowered = change(series.meta.id, RearingSeriesInput("2026-1", graft, grafted = 14))

        assertEquals(setOf(ValidationError.REARING_ACCEPTED_OUT_OF_RANGE), (lowered as WriteResult.Rejected).errors)
        val saved = checkNotNull(rearing.observeSeries(series.meta.id).first())
        assertEquals(listOf(20, 15, 12, 10, 8), listOf(saved.grafted, saved.accepted, saved.capped, saved.hatched, saved.laying))
    }

    private val hives by lazy { RoomHiveRepository(db, clock, ids, devices) { ZoneOffset.UTC } }

    private suspend fun hive(number: String, type: HiveType?): UUID =
        (hives.create(HiveInput(number = number, type = type)) as WriteResult.Saved).value.meta.id

    private suspend fun nucs(series: RearingSeries) = rearing.observeCells(series.meta.id).first()

    private fun errorsOf(result: WriteResult<*>) = (result as WriteResult.Rejected).errors

    @Test
    fun `RS-14 mating nucs are saved at once with the same day, in mating nuc hives or with free numbers, and are no colonies`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft))
        val box = hive("BK-1", HiveType.MATING_NUC)

        rearing.addCells(series.meta.id, RearingNucsInput(listOf(box), listOf("7", "8"), today))

        assertEquals(listOf(box to null, null to "7", null to "8"), nucs(series).map { it.hiveId to it.label })
        assertEquals(listOf<LocalDate?>(today, today, today), nucs(series).map { it.givenDate })
        assertEquals(emptyList<Any>(), colonies.observeAll().first())
        assertEquals(emptyList<Any>(), colonies.observeOpenPlacements().first())
    }

    @Test
    fun `RS-14 only a hive of the type mating nuc, each hive and number once per series, all or none`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft))
        val other = made(RearingSeriesInput("2026-2", graft))
        val box = hive("BK-1", HiveType.MATING_NUC)
        val dadant = hive("D-1", HiveType.DADANT)
        val plain = hive("V-1", null)

        assertEquals(setOf(ValidationError.REARING_NUC_HIVE_INVALID), errorsOf(rearing.addCells(series.meta.id, RearingNucsInput(listOf(box, dadant)))))
        assertEquals(setOf(ValidationError.REARING_NUC_HIVE_INVALID), errorsOf(rearing.addCells(series.meta.id, RearingNucsInput(listOf(plain)))))
        assertEquals(setOf(ValidationError.DATE_IN_FUTURE), errorsOf(rearing.addCells(series.meta.id, RearingNucsInput(labels = listOf("1"), givenDate = today.plusDays(1)))))
        assertEquals(emptyList<RearingCell>(), nucs(series))

        rearing.addCells(series.meta.id, RearingNucsInput(listOf(box), listOf("7")))
        assertEquals(setOf(ValidationError.REARING_NUC_HIVE_USED), errorsOf(rearing.addCells(series.meta.id, RearingNucsInput(listOf(box)))))
        assertEquals(setOf(ValidationError.REARING_NUC_NUMBER_USED), errorsOf(rearing.addCells(series.meta.id, RearingNucsInput(labels = listOf("7")))))
        // Another round in the same nuc is an entry of another series.
        rearing.addCells(other.meta.id, RearingNucsInput(listOf(box), listOf("7")))
        assertEquals(2, nucs(other).size)
    }

    @Test
    fun `RS-14 a mating nuc gets its outcome and is removed again`() = runTest {
        val series = made(RearingSeriesInput("2026-1", graft))
        rearing.addCells(series.meta.id, RearingNucsInput(labels = listOf("7", "8")))
        val (first, second) = nucs(series)

        rearing.updateCell(first.meta.id, RearingNucInput(label = "7", givenDate = today, outcome = RearingOutcome.LAYING))
        assertEquals(setOf(ValidationError.REARING_NUC_NUMBER_USED), errorsOf(rearing.updateCell(first.meta.id, RearingNucInput(label = "8"))))
        rearing.deleteCell(second.meta.id)

        val kept = nucs(series).single()
        assertEquals(listOf("7", today, RearingOutcome.LAYING, 2), listOf(kept.label, kept.givenDate, kept.outcome, kept.meta.version))
        assertEquals(WriteResult.NotFound, rearing.deleteCell(second.meta.id))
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
