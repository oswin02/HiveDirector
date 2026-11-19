package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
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
    private val viewModel by lazy { BreedingStartViewModel(queens, formations, TEST_CLOCK, TEST_ZONE) }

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
    fun `CF-15 the modules are the same, whatever the gate says`() = runTest {
        // The page has no access to the gate: nothing is hidden, nothing locked.
        val modules = viewModel.state.first { it.isNotEmpty() }

        assertEquals(3, modules.size)
    }
}
