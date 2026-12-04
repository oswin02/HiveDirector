package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.StepColony
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.hive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// RS-04, RS-08, RS-09: the page of a rearing series and the link of its tasks.
class RearingSeriesViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val rearing = FakeRearingRepository()
    private val queens = FakeQueenRepository()
    private val colonies = FakeColonyRepository()
    private val treatments = FakeTreatmentRepository()
    private val hives = FakeHiveRepository()
    private val linde = colony("Linde")
    private val series = series("2026-1", "2026-10-26").copy(starterColonyId = linde.meta.id, grafted = 12, notes = "Regen")

    init {
        hives.hives.value = emptyList()
        colonies.colonies.value = listOf(linde)
        rearing.series.value = listOf(series)
        rearing.tasks.value = listOf(
            Task(testMeta(), linde.meta.id, TODAY, "Check capping", rearingSeriesId = series.meta.id),
            Task(testMeta(), linde.meta.id, TODAY.minusDays(5), "Graft", doneAt = CHANGED_AT, rearingSeriesId = series.meta.id),
        )
    }

    private fun viewModel(id: UUID = series.meta.id) = RearingSeriesViewModel(id, rearing, queens, colonies, hives, treatments, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `RS-04 the page shows the data, the day since grafting, the tasks by date with done and open, and the counts`() {
        val page = checkNotNull(viewModel().state.value.page)

        assertEquals("2026-1", page.series.name)
        assertEquals(5, page.day)
        assertEquals("Linde", page.series.starter?.name)
        assertEquals("Regen", page.notes)
        assertEquals(listOf("Graft" to true, "Check capping" to false), page.tasks.map { it.title to it.done })
        assertEquals(listOf(CountKind.GRAFTED to 12), page.series.counts)
    }

    @Test
    fun `RS-08 cancelling asks for the date, deletes the open tasks and keeps the series`() {
        val viewModel = viewModel()

        viewModel.requestCancel()
        assertEquals(TODAY, viewModel.state.value.cancelling)
        viewModel.pickCancelDate(TODAY.minusDays(1))
        viewModel.confirmCancel()

        assertNull(viewModel.state.value.cancelling)
        assertEquals(TODAY.minusDays(1), viewModel.state.value.page?.series?.cancelled)
        assertEquals(listOf("Graft"), rearing.tasks.value.map { it.title })
    }

    @Test
    fun `RS-08 dismissing the confirmation changes nothing`() {
        val viewModel = viewModel()

        viewModel.requestCancel()
        viewModel.dismissCancel()

        assertNull(viewModel.state.value.cancelling)
        assertNull(rearing.series.value.single().cancelledDate)
    }

    @Test
    fun `RS-08 the page of a deleted series closes`() {
        val viewModel = viewModel()

        rearing.series.value = emptyList()

        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `RS-09 a task of a series shows the name of the series, a deleted series is said so`() {
        assertEquals(SeriesLinkState(loading = false, name = "2026-1"), RearingSeriesLinkViewModel(series.meta.id, rearing).state.value)
        assertEquals(SeriesLinkState(loading = false, name = null), RearingSeriesLinkViewModel(UUID(0, 5), rearing).state.value)
    }

    @Test
    fun `RS-10 the page hints at a treatment in the days of the series`() {
        val oxal = treatment(linde, "2026-10-30", withdrawalDays = 0)
        treatments.treatments.value = listOf(oxal)

        val hints = checkNotNull(viewModel().state.value.page).hints

        assertEquals(listOf(SeriesHint.Treated(StepColony.STARTER, SeriesColony(linde.meta.id, "Linde", deleted = false), listOf(TreatedOn("Oxalsäure", oxal.date)))), hints)
    }

    @Test
    fun `RS-12 the page shows the acceptance and success rate`() {
        rearing.series.value = listOf(series.copy(accepted = 9))

        val shown = checkNotNull(viewModel().state.value.page).series

        assertEquals(75, shown.acceptanceRate)
        assertNull(shown.successRate)
    }

    @Test
    fun `RS-04 RS-14 the page lists the mating nucs with their hive or number, day and outcome`() {
        val box = hive("BK-1", type = HiveType.MATING_NUC)
        hives.hives.value = listOf(box)
        val inHive = RearingCell(testMeta(), series.meta.id, hiveId = box.meta.id, givenDate = TODAY, outcome = RearingOutcome.LAYING)
        val numbered = RearingCell(testMeta(), series.meta.id, label = "7")
        val goneHive = RearingCell(testMeta(), series.meta.id, hiveId = UUID(0, 99))
        rearing.cells.value = listOf(inHive, numbered, goneHive)

        val nucs = checkNotNull(viewModel().state.value.page).nucs

        assertEquals(
            listOf(NucName.InHive(box.meta.id, "BK-1"), NucName.Number("7"), NucName.DeletedHive),
            nucs.map { it.name },
        )
        assertEquals(listOf(TODAY, null, null), nucs.map { it.givenDate })
        assertEquals(listOf(RearingOutcome.LAYING, RearingOutcome.OPEN, RearingOutcome.OPEN), nucs.map { it.outcome })
    }

    @Test
    fun `RS-14 a long list of mating nucs shows 20 until all are asked for`() {
        rearing.cells.value = (1..25).map { RearingCell(testMeta(), series.meta.id, label = "$it") }
        val viewModel = viewModel()
        assertEquals(20, viewModel.state.value.page?.nucs?.size)
        assertEquals(true, viewModel.state.value.page?.moreNucs)

        viewModel.showAllNucs()

        assertEquals(25, viewModel.state.value.page?.nucs?.size)
        assertEquals(false, viewModel.state.value.page?.moreNucs)
    }

    @Test
    fun `RS-16 with mating nucs the page counts the laying ones, also for the rate`() {
        rearing.series.value = listOf(series.copy(laying = 11))
        rearing.cells.value = listOf(
            RearingCell(testMeta(), series.meta.id, label = "1", outcome = RearingOutcome.LAYING),
            RearingCell(testMeta(), series.meta.id, label = "2", outcome = RearingOutcome.FAILED),
        )

        val shown = checkNotNull(viewModel().state.value.page).series

        assertEquals(listOf(CountKind.GRAFTED to 12, CountKind.LAYING to 1), shown.counts)
        assertEquals(8, shown.successRate)
    }
}
