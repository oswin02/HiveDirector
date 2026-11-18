package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.QueenColour
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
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

// QN-01, QN-03 to QN-07, QN-10, HM-23, HM-26: the form of a queen.
class QueenEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val queens = FakeQueenRepository()

    private fun viewModel(id: UUID? = null, colonyId: UUID? = null) = QueenEditViewModel(id, colonyId, queens, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `HM-26 the year is picked from the current year back to six years ago, newest first, with its marking colour`() {
        // Today is 31 October 2026.
        val years = viewModel().state.value.years

        assertEquals((2026 downTo 2020).toList(), years.map { it.year })
        assertEquals(QueenColour.WHITE, years.first().colour)
        assertEquals(QueenColour.BLUE, years[1].colour)
    }

    @Test
    fun `HM-26 an older year already stored stays in the list`() {
        val old = queen(2015)
        queens.queens.value = listOf(old)

        assertEquals((2026 downTo 2020).toList() + 2015, viewModel(old.meta.id).state.value.years.map { it.year })
    }

    @Test
    fun `QN-01 a queen is saved with a year and the form closes`() {
        val viewModel = viewModel()

        viewModel.update(QueenForm(year = 2025, number = " BZ 7 ", line = "Troiseck", marked = true))
        viewModel.save()

        val saved = queens.queens.value.single()
        assertEquals(listOf(2025, "BZ 7", "Troiseck", true), listOf(saved.year, saved.studbookNumber, saved.line, saved.marked))
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `QN-01 QN-04 without year and number, or with a number another queen has, the error stands at its field`() {
        queens.queens.value = listOf(queen(number = "BZ 7"))
        val viewModel = viewModel()

        viewModel.update(QueenForm(notes = "Carnica"))
        viewModel.save()
        assertEquals(mapOf(QueenField.YEAR to ValidationError.QUEEN_YEAR_OR_NUMBER_MISSING), viewModel.state.value.errors)

        viewModel.update(QueenForm(number = "bz7"))
        viewModel.save()
        assertEquals(mapOf(QueenField.NUMBER to ValidationError.QUEEN_NUMBER_TAKEN), viewModel.state.value.errors)
    }

    @Test
    fun `QN-03 changing the status sets its date to today, which can be changed`() {
        val q = queen(2024)
        queens.queens.value = listOf(q)
        val viewModel = viewModel(q.meta.id)

        viewModel.update(viewModel.state.value.form.copy(status = QueenStatus.DEAD))
        assertEquals(TODAY, viewModel.state.value.form.statusDate)
        viewModel.update(viewModel.state.value.form.copy(statusDate = LocalDate.parse("2026-10-01")))
        viewModel.save()

        assertEquals(QueenStatus.DEAD to LocalDate.parse("2026-10-01"), queens.queens.value.single().let { it.status to it.statusDate })
    }

    @Test
    fun `QN-05 the mothers to pick are the own queens except the queen herself and her descendants`() {
        val grandmother = queen(2020)
        val mother = queen(2022, motherId = grandmother.meta.id)
        val daughter = queen(2024, motherId = mother.meta.id)
        val stranger = queen(2021)
        queens.queens.value = listOf(grandmother, mother, daughter, stranger)

        val mothers = viewModel(mother.meta.id).state.value.mothers.map { it.id }

        assertEquals(setOf(grandmother.meta.id, stranger.meta.id), mothers.toSet())
    }

    @Test
    fun `QN-10 a new queen from a colony heads it from the start date in the form`() {
        val linde = colony("Linde")
        val viewModel = viewModel(colonyId = linde.meta.id)
        assertEquals(TODAY, viewModel.state.value.form.from)

        viewModel.update(viewModel.state.value.form.copy(year = 2026, from = LocalDate.parse("2026-06-01")))
        viewModel.save()

        val assignment = queens.assignments.value.single()
        assertEquals(listOf(linde.meta.id, queens.queens.value.single().meta.id, LocalDate.parse("2026-06-01")), listOf(assignment.colonyId, assignment.queenId, assignment.from))
    }

    @Test
    fun `QN-13 a new queen in a colony that has one asks what became of the old one, replaced unless chosen otherwise`() {
        val linde = colony("Linde")
        val old = queen(2022)
        queens.queens.value = listOf(old)
        queens.assignments.value = listOf(queenAssignment(old, linde, "2023-04-01"))
        val viewModel = viewModel(colonyId = linde.meta.id)
        assertEquals(old.meta.id, viewModel.state.value.previousQueen?.id)
        assertEquals(QueenStatus.REPLACED, viewModel.state.value.previousStatus)

        viewModel.update(viewModel.state.value.form.copy(year = 2026))
        viewModel.save()

        assertEquals(QueenStatus.REPLACED, queens.queens.value.first { it.meta.id == old.meta.id }.status)
        assertEquals(TODAY, queens.assignments.value.first { it.queenId == old.meta.id }.to)
    }

    @Test
    fun `QN-13 the beekeeper can decline the status change of the old queen when adding a new one`() {
        val linde = colony("Linde")
        val old = queen(2022)
        queens.queens.value = listOf(old)
        queens.assignments.value = listOf(queenAssignment(old, linde, "2023-04-01"))
        val viewModel = viewModel(colonyId = linde.meta.id)

        viewModel.selectPreviousStatus(null)
        viewModel.update(viewModel.state.value.form.copy(year = 2026))
        viewModel.save()

        assertEquals(QueenStatus.ACTIVE, queens.queens.value.first { it.meta.id == old.meta.id }.status)
    }

    @Test
    fun `QN-13 a colony without a queen asks nothing`() {
        val viewModel = viewModel(colonyId = colony("Linde").meta.id)

        assertNull(viewModel.state.value.previousQueen)
    }

    @Test
    fun `LF-13 a saved queen is deleted after one question, with her assignments`() {
        val linde = colony("Linde")
        val q = queen(2024)
        queens.queens.value = listOf(q)
        queens.assignments.value = listOf(queenAssignment(q, linde, "2025-04-01"))
        val viewModel = viewModel(q.meta.id)

        viewModel.requestDelete()
        assertTrue(viewModel.state.value.confirmingDelete)
        viewModel.confirmDelete()

        assertEquals(emptyList<Any>(), queens.queens.value)
        assertEquals(emptyList<Any>(), queens.assignments.value)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `a queen that no longer exists closes the form`() {
        val viewModel = viewModel(UUID.randomUUID())

        assertTrue(viewModel.state.value.closed)
        assertNull(viewModel.state.value.form.year)
    }
}
