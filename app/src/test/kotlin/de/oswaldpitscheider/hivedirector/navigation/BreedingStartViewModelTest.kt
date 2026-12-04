package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.feature.rearing.MatingStationListRoute
import de.oswaldpitscheider.hivedirector.feature.rearing.RearingListRoute
import java.time.LocalDate
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.colonyFormation
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.feature.formation.ColonyFormationRoute
import de.oswaldpitscheider.hivedirector.feature.formation.FormedColoniesRoute
import de.oswaldpitscheider.hivedirector.feature.queens.QueensRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// CF-01, CF-15: the start page of the area Breeding.
class BreedingStartViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val queens = FakeQueenRepository()
    private val formations = FakeColonyFormationRepository()
    private val rearing = FakeRearingRepository()
    private val tasks = FakeTaskRepository()
    private val view = FakeViewMode(extended = false)
    private val viewModel by lazy { BreedingStartViewModel(queens, formations, rearing, tasks, view, TEST_CLOCK, TEST_ZONE) }

    @Test
    fun `CF-01 the page has the modules queens, colony formation and formed colonies, in this order`() = runTest {
        val modules = viewModel.state.first { it.isNotEmpty() }

        assertEquals(listOf(QueensRoute, ColonyFormationRoute(), FormedColoniesRoute), modules.map { it.route })
    }

    @Test
    fun `CF-01 queens counts the active queens, formed colonies the formations of this year`() = runTest {
        queens.queens.value = listOf(queen(2026, "A"), queen(2025, "B"), queen(2024, "C", QueenStatus.DEAD), queen(2023, "D", QueenStatus.SOLD))
        val child = colony("Neu")
        formations.formations.value = listOf(
            colonyFormation(child, FormationKind.BROOD_SPLIT, "2026-05-01"),
            colonyFormation(child, FormationKind.PURCHASED, "2026-04-01"),
            colonyFormation(child, FormationKind.PACKAGE, "2025-04-01"),
        )

        val modules = viewModel.state.first { it.isNotEmpty() && it.first().count == 2 }

        assertEquals(listOf(2, null, 2), modules.map { it.count })
    }

    @Test
    fun `CF-15 queens and colony formation are the same in both views`() = runTest {
        val modules = viewModel.state.first { it.isNotEmpty() }

        assertEquals(3, modules.size)
    }

    @Test
    fun `RS-20 RS-23 the rearing series and mating stations show only in the extended view`() = runTest {
        view.extended.value = true

        val modules = viewModel.state.first { it.size == 5 }

        assertEquals(listOf(RearingListRoute, MatingStationListRoute), modules.takeLast(2).map { it.route })

        view.extended.value = false
        assertEquals(3, viewModel.state.first { it.size == 3 }.size)
    }

    @Test
    fun `RS-02 the module counts the running series`() = runTest {
        view.extended.value = true
        fun series(name: String, graft: LocalDate) = RearingSeries(testMeta(), name, graft)
        val recent = series("a", TODAY.minusDays(28))
        val over = series("b", TODAY.minusDays(29))
        val openTask = series("c", TODAY.minusDays(60))
        val cancelled = series("d", TODAY).copy(cancelledDate = TODAY)
        rearing.series.value = listOf(recent, over, openTask, cancelled)
        tasks.tasks.value = listOf(Task(testMeta(), null, TODAY, "x", rearingSeriesId = openTask.meta.id))

        fun List<BreedingModule>.running() = singleOrNull { it.route == RearingListRoute }?.count
        assertEquals(2, viewModel.state.first { (it.running() ?: 0) != 0 }.running())
    }
}
