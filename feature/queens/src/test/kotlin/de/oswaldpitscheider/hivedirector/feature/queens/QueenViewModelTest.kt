package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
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
import java.time.LocalDate
import java.util.UUID

// QN-02, QN-08, QN-11, QN-13: the page of a queen.
class QueenViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val queens = FakeQueenRepository()
    private val colonies = FakeColonyRepository()

    private fun viewModel(id: UUID) = QueenViewModel(id, queens, colonies, TEST_CLOCK, TEST_ZONE)

    private val QueenViewModel.page get() = state.value.page!!

    @Test
    fun `QN-02 QN-08 the page shows her colour and her pedigree, which ends at a mother from outside`() {
        val grandmother = queen(2021).copy(motherText = "Zucht Huber", line = "Troiseck")
        val mother = queen(2023, motherId = grandmother.meta.id)
        val q = queen(2025, motherId = mother.meta.id)
        queens.queens.value = listOf(grandmother, mother, q)

        val page = viewModel(q.meta.id).page

        assertEquals(QueenColour.BLUE, page.colour)
        assertEquals(listOf(2023, 2021), page.pedigree.map { it.year })
        assertEquals("Troiseck", page.pedigree.last().line)
        assertEquals("Zucht Huber", page.pedigreeEnd)
    }

    @Test
    fun `QN-11 the colonies she headed are listed newest first with their names and dates`() {
        val linde = colony("Linde")
        val bach = colony("Bach")
        val q = queen(2024)
        colonies.colonies.value = listOf(linde, bach)
        queens.queens.value = listOf(q)
        queens.assignments.value = listOf(queenAssignment(q, linde, "2024-05-01", "2025-06-01"), queenAssignment(q, bach, "2025-06-01"))

        val page = viewModel(q.meta.id).page

        assertEquals(listOf("Bach" to null, "Linde" to LocalDate.parse("2025-06-01")), page.colonies.map { it.colonyName to it.to })
        assertEquals(bach.meta.id, page.currentColonyId)
    }

    @Test
    fun `QN-13 ending her assignment because she died sets her status, the colony keeps no queen`() {
        val linde = colony("Linde")
        val q = queen(2024)
        colonies.colonies.value = listOf(linde)
        queens.queens.value = listOf(q)
        queens.assignments.value = listOf(queenAssignment(q, linde, "2024-05-01"))
        val viewModel = viewModel(q.meta.id)

        viewModel.requestEnd()
        assertEquals(TODAY to QueenStatus.DEAD, viewModel.state.value.ending!!.let { it.on to it.status })
        viewModel.updateEnd(viewModel.state.value.ending!!.copy(status = QueenStatus.DEAD))
        viewModel.confirmEnd()

        assertEquals(TODAY, queens.assignments.value.single().to)
        assertEquals(QueenStatus.DEAD, viewModel.page.status)
        assertNull(viewModel.state.value.ending)
        assertNull(viewModel.page.currentColonyId)
    }

    @Test
    fun `a deleted queen closes her page`() {
        assertTrue(viewModel(UUID.randomUUID()).state.value.closed)
    }
}
