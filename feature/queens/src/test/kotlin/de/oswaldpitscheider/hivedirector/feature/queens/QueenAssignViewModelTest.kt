package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.core.testing.queenAssignment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// QN-10, QN-12, QN-13: a queen comes to a colony.
class QueenAssignViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val queens = FakeQueenRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde")
    private val bach = colony("Bach")
    private val old = queen(2022)
    private val young = queen(2026)

    init {
        colonies.colonies.value = listOf(linde, bach)
        queens.queens.value = listOf(old, young)
        queens.assignments.value = listOf(queenAssignment(old, linde, "2023-04-01"))
    }

    private fun viewModel(colonyId: UUID? = null, queenId: UUID? = null) = QueenAssignViewModel(colonyId, queenId, queens, colonies, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `QN-10 QN-13 a new queen in a colony closes the old one's assignment, and she is replaced unless chosen otherwise`() {
        val viewModel = viewModel(colonyId = linde.meta.id)
        assertEquals(old.meta.id, viewModel.state.value.previousQueen?.id)
        assertEquals(QueenStatus.REPLACED, viewModel.state.value.previousStatus)
        assertEquals(TODAY, viewModel.state.value.from)

        viewModel.selectQueen(young.meta.id)
        viewModel.save()

        val byQueen = queens.assignments.value.associateBy { it.queenId }
        assertEquals(TODAY, byQueen.getValue(old.meta.id).to)
        assertNull(byQueen.getValue(young.meta.id).to)
        assertEquals(QueenStatus.REPLACED, queens.queens.value.first { it.meta.id == old.meta.id }.status)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `QN-13 the beekeeper can keep the status of the old queen`() {
        val viewModel = viewModel(colonyId = linde.meta.id)

        viewModel.selectQueen(young.meta.id)
        viewModel.selectPreviousStatus(null)
        viewModel.save()

        assertEquals(QueenStatus.ACTIVE, queens.queens.value.first { it.meta.id == old.meta.id }.status)
    }

    @Test
    fun `QN-12 moving a queen from her page picks the colony and leaves the old colony without a queen`() {
        val viewModel = viewModel(queenId = old.meta.id)
        assertEquals(setOf(linde.meta.id, bach.meta.id), viewModel.state.value.colonies.map { it.first }.toSet())

        viewModel.selectColony(bach.meta.id)
        viewModel.save()

        assertEquals(listOf(linde.meta.id to TODAY, bach.meta.id to null), queens.assignments.value.map { it.colonyId to it.to })
        assertEquals(QueenStatus.ACTIVE, queens.queens.value.first { it.meta.id == old.meta.id }.status)
    }

    @Test
    fun `QN-10 the queens to pick are the active ones not heading this colony, and a rejected choice shows its reason`() {
        val dead = queen(2021, status = QueenStatus.DEAD)
        queens.queens.value = queens.queens.value + dead
        val viewModel = viewModel(colonyId = linde.meta.id)

        assertEquals(listOf(young.meta.id), viewModel.state.value.queens.map { it.id })
        viewModel.save()
        assertEquals(ValidationError.QUEEN_NOT_FOUND, viewModel.state.value.error)
    }
}
