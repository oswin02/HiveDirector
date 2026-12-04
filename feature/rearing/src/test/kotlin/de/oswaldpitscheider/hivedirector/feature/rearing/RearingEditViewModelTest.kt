package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.StepColony
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.core.testing.queenAssignment
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

// RS-01, RS-05 to RS-08: the form of a rearing series.
class RearingEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val rearing = FakeRearingRepository()
    private val queens = FakeQueenRepository()
    private val colonies = FakeColonyRepository()
    private val settings = FakeSettingsRepository()
    private val treatments = FakeTreatmentRepository()
    private val linde = colony("Linde")
    private val gone = colony("Alt", ColonyStatus.DEAD)
    private val me = UUID(0, 42)

    init {
        colonies.colonies.value = listOf(linde, gone)
        queens.queens.value = listOf(queen(2025, "BZ 7"))
        settings.myPerson.value = me
    }

    private fun viewModel(id: UUID? = null) = RearingEditViewModel(id, rearing, queens, colonies, treatments, settings, TEXTS, TEST_CLOCK, TEST_ZONE)

    private fun RearingEditViewModel.change(change: RearingForm.() -> RearingForm) = update(state.value.form.change())

    @Test
    fun `RS-01 a new series proposes year and number, grafting today, and offers the active colonies`() {
        rearing.series.value = listOf(series("2026-1", "2026-05-02"))

        val state = viewModel().state.value

        assertEquals("2026-2", state.form.name)
        assertEquals(TODAY, state.form.graftDate)
        assertEquals(listOf("Linde"), state.colonies.map { it.name })
        assertEquals(1, state.queens.size)
    }

    @Test
    fun `RS-01 the proposed name follows the year of grafting until the name is typed`() {
        rearing.series.value = listOf(series("2027-1", "2027-05-02"))
        val viewModel = viewModel()

        viewModel.change { copy(graftDate = LocalDate.parse("2027-06-01")) }
        assertEquals("2027-2", viewModel.state.value.form.name)

        viewModel.change { copy(name = "Carnica") }
        viewModel.change { copy(graftDate = LocalDate.parse("2028-06-01")) }
        assertEquals("Carnica", viewModel.state.value.form.name)
    }

    @Test
    fun `RS-01 the own breeder queen and the text from outside replace each other`() {
        val viewModel = viewModel()
        val own = queens.queens.value.single().meta.id

        viewModel.change { copy(breederText = "Huber") }
        viewModel.change { copy(breederQueenId = own) }
        assertEquals("", viewModel.state.value.form.breederText)

        viewModel.change { copy(breederText = "Huber") }
        assertNull(viewModel.state.value.form.breederQueenId)
    }

    @Test
    fun `RS-05 the steps with their dates, those of the series saved last, station steps only with a station`() {
        val steps = RearingStep.table().map { if (it.step == RearingStep.LAYING) it.copy(day = 24, on = false) else it }
        rearing.series.value = listOf(series("2026-1", "2026-05-02").copy(steps = steps))
        val viewModel = viewModel()
        viewModel.change { copy(graftDate = LocalDate.parse("2026-11-10")) }

        val shown = viewModel.state.value.steps

        assertEquals(RearingStep.entries.filter { !it.atStation }, shown.map { it.step })
        assertEquals(StepRow(RearingStep.DRONES, -25, false, LocalDate.parse("2026-10-16")), shown.first())
        assertEquals(StepRow(RearingStep.LAYING, 24, false, LocalDate.parse("2026-12-04")), shown.last())
    }

    @Test
    fun `RS-05 RS-06 saving creates the series with the changed steps and a task for each step on, for this person`() {
        val viewModel = viewModel()
        viewModel.change { copy(graftDate = LocalDate.parse("2026-11-10"), starterId = linde.meta.id, grafted = "30") }
        viewModel.setStep(RearingStep.DRONES, -5, true)
        viewModel.setStep(RearingStep.LAYING, 28, false)
        viewModel.save()

        assertTrue(viewModel.state.value.closed)
        val saved = rearing.series.value.single()
        assertEquals("2026-1", saved.name)
        assertEquals(30, saved.grafted)
        assertEquals(RearingStepPlan(RearingStep.DRONES, -5, true), saved.plan(RearingStep.DRONES))
        assertEquals(me, rearing.requests.single().personId)
        assertEquals(8, rearing.tasks.value.size)
        assertEquals("GRAFT 2026-1", rearing.tasks.value.single { it.rearingStep == RearingStep.GRAFT }.title)
        assertFalse(rearing.tasks.value.any { it.rearingStep == RearingStep.LAYING })
    }

    @Test
    fun `RS-01 invalid input is shown at the fields and nothing is saved`() {
        val viewModel = viewModel()
        viewModel.change { copy(name = " ", grafted = "x") }
        viewModel.save()

        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, viewModel.state.value.errors[RearingField.GRAFTED])

        viewModel.change { copy(grafted = "501") }
        viewModel.save()

        val errors = viewModel.state.value.errors
        assertEquals(ValidationError.REARING_NAME_MISSING, errors[RearingField.NAME])
        assertEquals(ValidationError.REARING_GRAFTED_OUT_OF_RANGE, errors[RearingField.GRAFTED])
        assertTrue(rearing.series.value.isEmpty())
    }

    private fun saved(): UUID {
        val create = viewModel()
        create.change { copy(graftDate = LocalDate.parse("2026-11-10"), starterId = linde.meta.id) }
        create.save()
        return rearing.series.value.single().meta.id
    }

    @Test
    fun `RS-07 moving the day of grafting says how many tasks changed, then the form closes`() {
        val viewModel = viewModel(saved())
        assertEquals("2026-1", viewModel.state.value.form.name)

        viewModel.change { copy(graftDate = LocalDate.parse("2026-11-12")) }
        viewModel.save()

        assertEquals(8, viewModel.state.value.changedTasks)
        assertFalse(viewModel.state.value.closed)
        viewModel.acknowledgeChanges()
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `RS-07 a change that moves no task closes the form without a message`() {
        val viewModel = viewModel(saved())

        viewModel.change { copy(notes = "gut") }
        viewModel.save()

        assertNull(viewModel.state.value.changedTasks)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `RS-01 a saved series keeps its starter that is no longer active or deleted in the choice`() {
        rearing.series.value = listOf(series("2026-1", "2026-05-02").copy(starterColonyId = gone.meta.id, finisherColonyId = UUID(0, 99)))

        val state = viewModel(rearing.series.value.single().meta.id).state.value

        assertEquals(setOf("Linde", "Alt", null), state.colonies.map { it.name }.toSet())
        assertTrue(state.colonies.single { it.id == UUID(0, 99) }.deleted)
    }

    @Test
    fun `RS-08 deleting asks first, then removes the series with its open tasks`() {
        val viewModel = viewModel(saved())

        viewModel.requestDelete()
        assertTrue(viewModel.state.value.confirmingDelete)
        viewModel.confirmDelete()

        assertTrue(viewModel.state.value.closed)
        assertTrue(rearing.series.value.isEmpty())
        assertTrue(rearing.tasks.value.isEmpty())
    }

    @Test
    fun `RS-10 the form hints at a treatment in the days of the series and at a colony that is not active, and still saves`() {
        val oxal = treatment(linde, "2026-11-12", withdrawalDays = 0)
        treatments.treatments.value = listOf(oxal)
        val viewModel = viewModel()
        assertEquals(emptyList<SeriesHint>(), viewModel.state.value.hints)

        viewModel.change { copy(graftDate = LocalDate.parse("2026-11-10"), starterId = linde.meta.id) }
        assertEquals(listOf(SeriesHint.Treated(StepColony.STARTER, SeriesColony(linde.meta.id, "Linde", deleted = false), listOf(TreatedOn("Oxalsäure", oxal.date)))), viewModel.state.value.hints)

        viewModel.save()
        assertTrue(viewModel.state.value.closed)

        colonies.colonies.value = listOf(linde.copy(status = ColonyStatus.DEAD), gone)
        val saved = viewModel(rearing.series.value.single().meta.id).state.value
        assertEquals(StepColony.STARTER, (saved.hints.first() as SeriesHint.NotActive).role)
    }

    @Test
    fun `RS-11 the form hints that the colony of the breeder queen is excluded from breeding, with the reason`() {
        val mother = queens.queens.value.single()
        colonies.colonies.value = listOf(linde.copy(breedingExclusion = BreedingExclusion.CHALKBROOD), gone)
        queens.assignments.value = listOf(queenAssignment(mother, linde, "2025-06-01"))
        val viewModel = viewModel()
        assertNull(viewModel.state.value.exclusion)

        viewModel.change { copy(breederQueenId = mother.meta.id) }

        assertEquals(BreedingExclusion.CHALKBROOD, viewModel.state.value.exclusion)
    }

    @Test
    fun `RS-11 no hint for a queen whose assignment has ended`() {
        val mother = queens.queens.value.single()
        colonies.colonies.value = listOf(linde.copy(breedingExclusion = BreedingExclusion.OTHER), gone)
        queens.assignments.value = listOf(queenAssignment(mother, linde, "2025-06-01", "2026-06-01"))
        val viewModel = viewModel()

        viewModel.change { copy(breederQueenId = mother.meta.id) }

        assertNull(viewModel.state.value.exclusion)
    }

    @Test
    fun `RS-12 a saved series takes the counts, each at its field when it is above the one before`() {
        val id = saved()
        val viewModel = viewModel(id)

        viewModel.change { copy(grafted = "20", accepted = "21", capped = "x") }
        viewModel.save()
        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, viewModel.state.value.errors[RearingField.CAPPED])

        viewModel.change { copy(capped = "") }
        viewModel.save()
        assertEquals(ValidationError.REARING_ACCEPTED_OUT_OF_RANGE, viewModel.state.value.errors[RearingField.ACCEPTED])

        viewModel.change { copy(accepted = "15", capped = "12", hatched = "10", laying = "0") }
        viewModel.save()

        assertTrue(viewModel.state.value.closed)
        val series = rearing.series.value.single()
        assertEquals(listOf(20, 15, 12, 10, 0), listOf(series.grafted, series.accepted, series.capped, series.hatched, series.laying))
        assertEquals("15", viewModel(id).state.value.form.accepted)
    }

    @Test
    fun `RS-16 with mating nucs the laying number is counted and not typed`() {
        val id = saved()
        rearing.cells.value = listOf(
            RearingCell(testMeta(), id, label = "1", outcome = RearingOutcome.LAYING),
            RearingCell(testMeta(), id, label = "2", outcome = RearingOutcome.LAYING),
        )
        val viewModel = viewModel(id)
        assertEquals(2, viewModel.state.value.layingNucs)

        // More laying nucs than hatched queens, and something typed before: neither stops saving.
        viewModel.change { copy(grafted = "20", hatched = "1", laying = "x") }
        viewModel.save()

        assertTrue(viewModel.state.value.closed)
        assertNull(rearing.series.value.single().laying)
    }

    @Test
    fun `RS-16 without mating nucs the laying number is typed`() {
        assertNull(viewModel(saved()).state.value.layingNucs)
    }
}
