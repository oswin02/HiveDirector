package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// RS-03: the list of the rearing series.
class RearingListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val rearing = FakeRearingRepository()
    private val queens = FakeQueenRepository()
    private val colonies = FakeColonyRepository()
    private val mother = queen(2025, "BZ 7")
    private val starter = colony("Linde")

    init {
        queens.queens.value = listOf(mother)
        colonies.colonies.value = listOf(starter)
        rearing.series.value = listOf(
            series("2025-1", "2025-05-20").copy(breederText = "Huber"),
            series("2026-2", "2026-06-10").copy(
                breederQueenId = mother.meta.id, starterColonyId = starter.meta.id, finisherColonyId = UUID(0, 99), grafted = 20, accepted = 14,
            ),
            series("2026-1", "2026-05-02").copy(breederQueenId = UUID(0, 98), cancelledDate = java.time.LocalDate.parse("2026-05-04")),
        )
    }

    private fun viewModel() = RearingListViewModel(rearing, queens, colonies)

    @Test
    fun `RS-03 newest day of grafting first, with breeder queen, starter, finisher and the entered counts`() {
        val rows = viewModel().state.value.rows

        assertEquals(listOf("2026-2", "2026-1", "2025-1"), rows.map { it.name })
        val first = rows.first()
        assertEquals(Breeder.Own(mother.meta.id, 2025, "BZ 7"), first.breeder)
        assertEquals(SeriesColony(starter.meta.id, "Linde", deleted = false), first.starter)
        assertEquals(SeriesColony(UUID(0, 99), null, deleted = true), first.finisher)
        assertEquals(listOf(CountKind.GRAFTED to 20, CountKind.ACCEPTED to 14), first.counts)
        assertEquals(Breeder.Deleted, rows[1].breeder)
        assertEquals("2026-05-04", rows[1].cancelled.toString())
        assertEquals(Breeder.Outside("Huber"), rows[2].breeder)
        assertNull(rows[2].starter)
    }

    @Test
    fun `RS-03 the list is filtered by year, the years are those that have series`() {
        val viewModel = viewModel()
        assertEquals(listOf(2026, 2025), viewModel.state.value.years)

        viewModel.setYear(2025)

        assertEquals(listOf("2025-1"), viewModel.state.value.rows.map { it.name })
        assertEquals(listOf(2026, 2025), viewModel.state.value.years)
    }

    @Test
    fun `RS-13 below the filter of a year stand the totals of its series that are not cancelled, with both rates`() {
        rearing.series.value = rearing.series.value + series("2026-3", "2026-07-01").copy(grafted = 10, laying = 6)
        val viewModel = viewModel()
        assertNull(viewModel.state.value.totals)

        viewModel.setYear(2026)

        val totals = checkNotNull(viewModel.state.value.totals)
        assertEquals(listOf(CountKind.GRAFTED to 30, CountKind.ACCEPTED to 14, CountKind.LAYING to 6), totals.counts)
        assertEquals(70, totals.acceptanceRate)
        assertEquals(60, totals.successRate)
        val first = viewModel.state.value.rows.single { it.name == "2026-2" }
        assertEquals(70, first.acceptanceRate)
    }

    @Test
    fun `RS-13 a year without numbers has no totals`() {
        val viewModel = viewModel()

        viewModel.setYear(2025)

        assertNull(viewModel.state.value.totals)
    }

    @Test
    fun `RS-16 the list, its totals and rates count the laying mating nucs of a series that has nucs`() {
        val first = series("2026-3", "2026-07-01").copy(grafted = 10, laying = 9)
        rearing.series.value = listOf(first)
        rearing.cells.value = listOf(
            RearingCell(testMeta(), first.meta.id, label = "1", outcome = RearingOutcome.LAYING),
            RearingCell(testMeta(), first.meta.id, label = "2"),
        )
        val viewModel = viewModel()
        viewModel.setYear(2026)

        assertEquals(10, viewModel.state.value.rows.single().successRate)
        assertEquals(listOf(CountKind.GRAFTED to 10, CountKind.LAYING to 1), viewModel.state.value.totals?.counts)
        assertEquals(10, viewModel.state.value.totals?.successRate)
    }
}
