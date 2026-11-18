package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeVarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.needleTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// BT-09: the form of a needle test.
class NeedleTestEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val tests = FakeVarroaTestRepository()
    private val linde = colony("Linde")

    private fun viewModel(id: UUID? = null, colonyId: UUID? = linde.meta.id) = NeedleTestEditViewModel(id, colonyId, tests, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `BT-09 a new test starts today with 100 cells tested and shows no percentage yet`() {
        val state = viewModel().state.value

        assertEquals(NeedleTestForm(date = TODAY, tested = "100", cleared = ""), state.form)
        assertNull(state.percent)
    }

    @Test
    fun `BT-09 the percentage cleared shows while the numbers are typed`() {
        val viewModel = viewModel()

        viewModel.update(viewModel.state.value.form.copy(cleared = "87"))

        assertEquals(87.0, viewModel.state.value.percent)
    }

    @Test
    fun `BT-09 the test is saved with its colony and the form closes`() {
        val viewModel = viewModel()

        viewModel.update(NeedleTestForm(date = TODAY.minusDays(1), tested = "50", cleared = "45"))
        viewModel.save()

        val saved = tests.needleTests.value.single()
        assertEquals(listOf(linde.meta.id, TODAY.minusDays(1), 50, 45), listOf(saved.colonyId, saved.date, saved.cellsTested, saved.cellsCleared))
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `BT-09 more cleared cells than tested is rejected at the field and nothing is saved`() {
        val viewModel = viewModel()

        viewModel.update(NeedleTestForm(date = TODAY, tested = "100", cleared = "101"))
        viewModel.save()

        assertEquals(mapOf(NeedleTestField.CLEARED to ValidationError.NEEDLE_CELLS_CLEARED_OUT_OF_RANGE), viewModel.state.value.errors)
        assertTrue(tests.needleTests.value.isEmpty())
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `BT-09 numbers that are not whole are rejected at their fields`() {
        val viewModel = viewModel()

        viewModel.update(NeedleTestForm(date = TODAY, tested = "1,5", cleared = ""))
        viewModel.save()

        assertEquals(
            mapOf(NeedleTestField.TESTED to ValidationError.NUMBER_INVALID_FORMAT, NeedleTestField.CLEARED to ValidationError.NUMBER_INVALID_FORMAT),
            viewModel.state.value.errors,
        )
    }

    @Test
    fun `BT-09 a saved test is shown in the form, can be changed and is deleted after confirmation`() {
        val saved = needleTest(linde, "2026-06-01", tested = 100, cleared = 80)
        tests.needleTests.value = listOf(saved)
        val viewModel = viewModel(id = saved.meta.id, colonyId = null)

        assertEquals(NeedleTestForm(date = saved.date, tested = "100", cleared = "80"), viewModel.state.value.form)
        viewModel.update(viewModel.state.value.form.copy(cleared = "90"))
        viewModel.save()
        assertEquals(90, tests.needleTests.value.single().cellsCleared)

        val again = viewModel(id = saved.meta.id, colonyId = null)
        again.requestDelete()
        assertTrue(again.state.value.confirmingDelete)
        again.confirmDelete()
        assertTrue(tests.needleTests.value.isEmpty())
        assertTrue(again.state.value.closed)
    }

    @Test
    fun `a missing test closes the form`() {
        assertTrue(viewModel(id = UUID.randomUUID(), colonyId = null).state.value.closed)
    }
}
