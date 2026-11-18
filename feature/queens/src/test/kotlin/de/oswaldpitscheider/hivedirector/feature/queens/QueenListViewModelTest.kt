package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.core.testing.queenAssignment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// QN-01 to QN-03: the list of queens.
class QueenListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val queens = FakeQueenRepository()
    private val colonies = FakeColonyRepository()

    @Test
    fun `QN-02 QN-03 the active queens are listed with year, colour and the colony they head, all of them on request`() {
        val linde = colony("Linde")
        val young = queen(2025, number = "BZ 7")
        val dead = queen(2022, status = QueenStatus.DEAD)
        colonies.colonies.value = listOf(linde)
        queens.queens.value = listOf(young, dead)
        queens.assignments.value = listOf(queenAssignment(young, linde, "2025-05-01"))
        val viewModel = QueenListViewModel(queens, colonies)

        val row = viewModel.state.value.rows.single()
        assertEquals(listOf<Any?>(2025, QueenColour.BLUE, "BZ 7", "Linde"), listOf(row.year, row.colour, row.number, row.colonyName))

        viewModel.showAll(true)
        assertEquals(listOf(QueenStatus.ACTIVE, QueenStatus.DEAD), viewModel.state.value.rows.map { it.status })
    }
}
