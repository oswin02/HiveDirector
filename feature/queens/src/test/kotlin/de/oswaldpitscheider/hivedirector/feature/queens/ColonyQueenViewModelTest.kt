package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.core.testing.queenAssignment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

// QN-11: the queen section of the colony detail.
class ColonyQueenViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val queens = FakeQueenRepository()

    @Test
    fun `QN-11 the colony shows its current queen and its queen history, newest first, with the dates`() {
        val linde = colony("Linde")
        val first = queen(2022)
        val second = queen(2025, number = "BZ 7")
        queens.queens.value = listOf(first, second)
        queens.assignments.value = listOf(queenAssignment(first, linde, "2022-05-01", "2025-06-01"), queenAssignment(second, linde, "2025-06-01"))

        val state = ColonyQueenViewModel(linde.meta.id, queens).state.value

        assertEquals(second.meta.id, state.current?.queenId)
        assertEquals(listOf(2025 to null, 2022 to LocalDate.parse("2025-06-01")), state.history.map { it.year to it.to })
    }

    @Test
    fun `QN-11 a colony without a queen has no current one`() {
        val linde = colony("Linde")
        val gone = queen(2022)
        queens.queens.value = listOf(gone)
        queens.assignments.value = listOf(queenAssignment(gone, linde, "2022-05-01", "2025-06-01"))

        val state = ColonyQueenViewModel(linde.meta.id, queens).state.value

        assertNull(state.current)
        assertEquals(1, state.history.size)
    }
}
