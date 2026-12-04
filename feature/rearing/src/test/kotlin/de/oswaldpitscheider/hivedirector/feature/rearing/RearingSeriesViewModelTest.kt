package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.StepColony
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.calculation.StationHint
import de.oswaldpitscheider.hivedirector.core.testing.FakeMatingStationRepository
import java.time.LocalDate
import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingQueenRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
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

    private val stations = FakeMatingStationRepository()
    private val rearing = FakeRearingRepository(stations)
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

    private fun viewModel(id: UUID = series.meta.id) =
        RearingSeriesViewModel(id, rearing, queens, colonies, hives, treatments, stations, FakeRearingQueenRepository(rearing, queens), TEST_CLOCK, TEST_ZONE)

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

    private fun atStation(station: MatingStation) {
        rearing.series.value = listOf(series.copy(matingStationId = station.meta.id, matingStationName = "Hochtal", droneColony = "B12"))
    }

    private fun nucs(count: Int) = (1..count).map { RearingCell(testMeta(), series.meta.id, label = "$it") }

    @Test
    fun `RS-27 the page shows the station with its drone colony, opening times and rules`() {
        val station = saturdayStation("Neuer Name")
        stations.stations.value = listOf(station)
        atStation(station)

        val shown = viewModel().state.value.page?.station

        assertEquals(SeriesStation(station.meta.id, "Hochtal", "B12", station), shown)
    }

    @Test
    fun `RS-26 a deleted station leaves the copied name and drone colony, without opening times and fee`() {
        atStation(saturdayStation())
        rearing.cells.value = nucs(2)

        val page = checkNotNull(viewModel().state.value.page)

        assertEquals("Hochtal", page.station?.name)
        assertNull(page.station?.record)
        assertNull(page.fee)
        assertNull(page.stationNotice)
    }

    @Test
    fun `RS-29 the page says when no opening day is left for bringing`() {
        // Grafted 2026-10-26: bringing from 11-10.
        val station = saturdayStation(seasonEnd = LocalDate.parse("2026-11-08"))
        stations.stations.value = listOf(station)
        atStation(station)

        assertEquals(StationHint.NO_BRINGING_DAY, viewModel().state.value.page?.stationNotice?.hint)
    }

    @Test
    fun `RS-31 the fee of the station times all mating nucs, also those not shown`() {
        val station = saturdayStation()
        stations.stations.value = listOf(station)
        atStation(station)
        rearing.cells.value = nucs(23)

        val fee = viewModel().state.value.page?.fee

        assertEquals(StationFee(nucs = 23, feeCents = 800), fee)
        assertEquals(18_400L, fee?.totalCents)
    }

    @Test
    fun `RS-31 no fee without mating nucs, a fee or a station`() {
        val station = saturdayStation()
        stations.stations.value = listOf(station, saturdayStation("Frei").copy(feeCents = null))
        atStation(station)
        assertNull(viewModel().state.value.page?.fee)

        rearing.series.value = listOf(series)
        rearing.cells.value = nucs(1)
        assertNull(viewModel().state.value.page?.fee)

        atStation(stations.stations.value.last())
        assertNull(viewModel().state.value.page?.fee)
    }

    @Test
    fun `RS-17 create queens proposes those hatched and not yet made, and the page counts them`() {
        rearing.series.value = listOf(series.copy(hatched = 3))
        val viewModel = viewModel()
        assertEquals(SeriesQueens(made = 0, left = 3), viewModel.state.value.page?.queens)

        viewModel.requestQueens()
        assertEquals("3", viewModel.state.value.creating?.count)
        viewModel.updateQueenCount("2")
        viewModel.confirmQueens()

        assertNull(viewModel.state.value.creating)
        assertEquals(2, queens.queens.value.count { it.rearingSeriesId == series.meta.id })
        assertEquals(SeriesQueens(made = 2, left = 1), viewModel.state.value.page?.queens)
    }

    @Test
    fun `RS-17 more queens than are left or no number are rejected in the dialog`() {
        rearing.series.value = listOf(series.copy(hatched = 3))
        val viewModel = viewModel()

        viewModel.requestQueens()
        viewModel.updateQueenCount("4")
        viewModel.confirmQueens()
        assertEquals(ValidationError.REARING_QUEENS_MORE_THAN_HATCHED, viewModel.state.value.creating?.error)
        viewModel.updateQueenCount("")
        viewModel.confirmQueens()
        assertEquals(ValidationError.REARING_QUEENS_COUNT_OUT_OF_RANGE, viewModel.state.value.creating?.error)

        viewModel.dismissQueens()
        assertNull(viewModel.state.value.creating)
        assertTrue(queens.queens.value.isEmpty())
    }

    @Test
    fun `RS-17 without a number hatched the dialog proposes none`() {
        val viewModel = viewModel()

        viewModel.requestQueens()

        assertEquals("", viewModel.state.value.creating?.count)
        assertNull(viewModel.state.value.page?.queens?.left)
    }
}
