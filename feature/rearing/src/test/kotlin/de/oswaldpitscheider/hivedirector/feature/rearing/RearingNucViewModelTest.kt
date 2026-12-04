package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HivesInRearing
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.calculation.NucSeries
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// RS-14, RS-15: the mating nucs of a series and the hive of one.
class RearingNucViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val rearing = FakeRearingRepository()
    private val hives = FakeHiveRepository()
    private val view = FakeViewMode()
    private val box1 = hive("BK-1", type = HiveType.MATING_NUC)
    private val box2 = hive("BK-2", type = HiveType.MATING_NUC)
    private val box100 = hive("BK-100", type = HiveType.MATING_NUC)
    private val retired = hive("BK-3", status = HiveStatus.RETIRED, type = HiveType.MATING_NUC)
    private val dadant = hive("D-1", type = HiveType.DADANT)
    private val series = series("2026-1", "2026-10-26")
    private val used = RearingCell(testMeta(), series.meta.id, hiveId = box2.meta.id)

    init {
        hives.hives.value = listOf(box100, box2, box1, retired, dadant)
        rearing.series.value = listOf(series)
        rearing.cells.value = listOf(used)
    }

    private fun adding() = RearingNucsAddViewModel(series.meta.id, rearing, hives, TEST_CLOCK, TEST_ZONE)

    private val queens = FakeQueenRepository()

    private fun editing(cell: RearingCell) = RearingNucEditViewModel(
        series.meta.id, cell.meta.id, rearing, hives, queens, FakeRearingQueenRepository(rearing, queens), { "Nuc $it" }, TEST_CLOCK, TEST_ZONE,
    )

    @Test
    fun `RS-14 new nucs offer the active mating nuc hives the series does not use yet, with today as the day`() {
        val state = adding().state.value

        assertEquals(listOf("BK-1", "BK-100"), state.hives.map { it.name })
        assertEquals(TODAY, state.form.givenDate)
    }

    @Test
    fun `RS-14 several nucs are added at once with the same day, hives and free numbers`() {
        val viewModel = adding()
        viewModel.toggle(box100.meta.id)
        viewModel.toggle(box1.meta.id)
        viewModel.update(viewModel.state.value.form.copy(numbers = "7, 8", givenDate = TODAY.minusDays(1)))

        viewModel.save()

        assertTrue(viewModel.state.value.closed)
        val added = rearing.cells.value.drop(1)
        assertEquals(listOf(box1.meta.id to null, box100.meta.id to null, null to "7", null to "8"), added.map { it.hiveId to it.label })
        assertEquals(setOf(TODAY.minusDays(1)), added.map { it.givenDate }.toSet())
    }

    @Test
    fun `RS-14 nothing chosen or a number already used is said at the form and saves nothing`() {
        rearing.cells.value += RearingCell(testMeta(), series.meta.id, label = "7")
        val viewModel = adding()

        viewModel.save()
        assertEquals(ValidationError.REARING_NUC_MISSING, viewModel.state.value.errors[NucField.NUMBER])

        viewModel.update(viewModel.state.value.form.copy(numbers = "7"))
        viewModel.save()
        assertEquals(ValidationError.REARING_NUC_NUMBER_USED, viewModel.state.value.errors[NucField.NUMBER])
        assertEquals(2, rearing.cells.value.size)
    }

    @Test
    fun `RS-14 a nuc is edited, with a hive or a number, its day and its outcome`() {
        val viewModel = editing(used)
        assertEquals(listOf("BK-1", "BK-2", "BK-100"), viewModel.state.value.hives.map { it.name })
        assertEquals(box2.meta.id, viewModel.state.value.form.hiveId)

        viewModel.update(viewModel.state.value.form.copy(number = "K 4"))
        assertNull(viewModel.state.value.form.hiveId)
        viewModel.update(viewModel.state.value.form.copy(hiveId = box1.meta.id))
        assertEquals("", viewModel.state.value.form.number)
        viewModel.update(viewModel.state.value.form.copy(outcome = RearingOutcome.LAYING, givenDate = TODAY))
        viewModel.save()

        assertTrue(viewModel.state.value.closed)
        val saved = rearing.cells.value.single()
        assertEquals(listOf(box1.meta.id, TODAY, RearingOutcome.LAYING), listOf(saved.hiveId, saved.givenDate, saved.outcome))
    }

    @Test
    fun `RS-14 a nuc is removed after a confirmation`() {
        val viewModel = editing(used)

        viewModel.requestDelete()
        assertTrue(viewModel.state.value.confirmingDelete)
        viewModel.confirmDelete()

        assertTrue(viewModel.state.value.closed)
        assertEquals(emptyList<RearingCell>(), rearing.cells.value)
    }

    @Test
    fun `RS-15 RS-20 the hive of a mating nuc names its running series, in the extended view only`() {
        val viewModel = HiveRearingSeriesViewModel(box2.meta.id, HivesInRearing(rearing, FakeTaskRepository(), view, TEST_CLOCK, TEST_ZONE))
        assertEquals(listOf(NucSeries(series.meta.id, "2026-1")), viewModel.series.value)

        view.extended.value = false
        assertEquals(emptyList<NucSeries>(), viewModel.series.value)

        view.extended.value = true
        rearing.series.value = listOf(series.copy(cancelledDate = TODAY))
        assertEquals(emptyList<NucSeries>(), viewModel.series.value)
    }

    @Test
    fun `RS-18 a nuc with the outcome laying offers one queen, linked to it, with the nuc in her notes`() {
        val viewModel = editing(used)
        assertFalse(viewModel.state.value.offersQueen)

        viewModel.update(viewModel.state.value.form.copy(outcome = RearingOutcome.LAYING))
        assertTrue(viewModel.state.value.offersQueen)
        viewModel.createQueen()

        val queen = queens.queens.value.single()
        assertEquals("Nuc BK-2", queen.notes)
        assertEquals(series.meta.id, queen.rearingSeriesId)
        val saved = rearing.cells.value.single()
        assertEquals(queen.meta.id, saved.queenId)
        assertEquals(RearingOutcome.LAYING, saved.outcome)
        assertEquals(queen.meta.id, viewModel.state.value.queen?.id)
        assertFalse(viewModel.state.value.offersQueen)
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `RS-18 a nuc whose queen was deleted offers one again, and the limit of RS-17 holds`() {
        rearing.series.value = listOf(series.copy(hatched = 0))
        val nuc = RearingCell(testMeta(), series.meta.id, label = "K-1", outcome = RearingOutcome.LAYING, queenId = UUID.randomUUID())
        rearing.cells.value = listOf(nuc)
        val viewModel = editing(nuc)
        assertTrue(viewModel.state.value.offersQueen)

        viewModel.createQueen()

        assertEquals(ValidationError.REARING_QUEENS_MORE_THAN_HATCHED, viewModel.state.value.queenError)
        assertTrue(queens.queens.value.isEmpty())
    }
}
