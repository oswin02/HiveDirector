package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeVarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.needleTest
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.core.testing.queenAssignment
import de.oswaldpitscheider.hivedirector.core.testing.sugarTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

// BT-09 to BT-11: the Varroa tests of the colony.
class ColonyVarroaViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val tests = FakeVarroaTestRepository()
    private val queens = FakeQueenRepository()
    private val view = FakeViewMode()

    private fun viewModel(colony: de.oswaldpitscheider.hivedirector.core.model.Colony) = ColonyVarroaViewModel(colony.meta.id, tests, queens, view)

    @Test
    fun `BT-11 both kinds of test are listed on the colony, newest first, with their result`() {
        val linde = colony("Linde")
        val other = colony("Akazie")
        tests.needleTests.value = listOf(needleTest(linde, "2026-06-01", tested = 100, cleared = 87), needleTest(other, "2026-06-20"))
        tests.sugarTests.value = listOf(sugarTest(linde, "2026-07-03", gross = 1524, empty = 830, mites = 5))

        val rows = viewModel(linde).state.value.rows

        assertEquals(listOf(LocalDate.parse("2026-07-03"), LocalDate.parse("2026-06-01")), rows.map { it.date })
        assertEquals(VarroaResult.Sugar(mites = 5, bees = 694, infestation = 0.7), rows[0].result)
        assertEquals(VarroaResult.Needle(tested = 100, cleared = 87, percent = 87.0), rows[1].result)
    }

    @Test
    fun `BT-11 QN-14 a test names the queen of its day, a later change of the queen does not change it`() {
        val linde = colony("Linde")
        val old = queen(2023, number = "A1")
        val new = queen(2025, number = "B2")
        queens.queens.value = listOf(old, new)
        queens.assignments.value = listOf(queenAssignment(old, linde, "2023-05-01", "2026-06-15"), queenAssignment(new, linde, "2026-06-15"))
        tests.needleTests.value = listOf(needleTest(linde, "2026-06-01"))
        tests.sugarTests.value = listOf(sugarTest(linde, "2026-07-01"))

        val rows = viewModel(linde).state.value.rows

        assertEquals(listOf(new.meta.id, old.meta.id), rows.map { it.queen?.id })
    }

    @Test
    fun `BT-11 a test of a colony that had no queen that day names none`() {
        val linde = colony("Linde")
        tests.needleTests.value = listOf(needleTest(linde, "2026-06-01"))

        assertNull(viewModel(linde).state.value.rows.single().queen)
    }

    @Test
    fun `QN-17 BU-02 the simplified view hides the Varroa section, the tests stay`() {
        val linde = colony("Linde")
        tests.needleTests.value = listOf(needleTest(linde, "2026-06-01"))
        val viewModel = viewModel(linde)
        assertTrue(viewModel.state.value.extended)

        view.extended.value = false

        assertFalse(viewModel.state.value.extended)
        assertEquals(1, viewModel.state.value.rows.size)
    }
}
