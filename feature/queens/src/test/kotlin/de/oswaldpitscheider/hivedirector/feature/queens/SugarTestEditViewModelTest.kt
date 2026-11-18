package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeVarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.sugarTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// BT-10: the form of a powdered sugar test.
class SugarTestEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val tests = FakeVarroaTestRepository()
    private val linde = colony("Linde")

    private fun viewModel(id: UUID? = null, colonyId: UUID? = linde.meta.id) = SugarTestEditViewModel(id, colonyId, tests, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `BT-10 bee weight, bees and infestation show while the numbers are typed, with comma or point`() {
        val viewModel = viewModel()
        assertNull(viewModel.state.value.result)

        viewModel.update(SugarTestForm(date = TODAY, gross = "152,4", empty = "83.0", mites = "5"))

        assertEquals(SugarTestResult(beeWeightTenths = 694, bees = 694, infestation = 0.7), viewModel.state.value.result)
    }

    @Test
    fun `BT-10 the test is saved with the weights in tenths of a gram and the form closes`() {
        val viewModel = viewModel()

        viewModel.update(SugarTestForm(date = TODAY, gross = "152,4", empty = "83", mites = "5"))
        viewModel.save()

        val saved = tests.sugarTests.value.single()
        assertEquals(listOf(linde.meta.id, 1524, 830, 5), listOf(saved.colonyId, saved.grossWeightTenths, saved.emptyWeightTenths, saved.mites))
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `BT-10 a gross weight below the empty weight is rejected at its field and shows no result`() {
        val viewModel = viewModel()

        viewModel.update(SugarTestForm(date = TODAY, gross = "80", empty = "83", mites = "5"))
        viewModel.save()

        assertNull(viewModel.state.value.result)
        assertEquals(mapOf(SugarTestField.GROSS to ValidationError.SUGAR_GROSS_BELOW_EMPTY), viewModel.state.value.errors)
        assertTrue(tests.sugarTests.value.isEmpty())
    }

    @Test
    fun `BT-10 weights with more than one decimal or letters are rejected at their fields`() {
        val viewModel = viewModel()

        viewModel.update(SugarTestForm(date = TODAY, gross = "152,45", empty = "abc", mites = ""))
        viewModel.save()

        assertEquals(
            mapOf(
                SugarTestField.GROSS to ValidationError.NUMBER_TOO_MANY_DECIMALS,
                SugarTestField.EMPTY to ValidationError.NUMBER_INVALID_FORMAT,
                SugarTestField.MITES to ValidationError.NUMBER_INVALID_FORMAT,
            ),
            viewModel.state.value.errors,
        )
    }

    @Test
    fun `BT-10 a saved test is shown in the form, can be changed and is deleted after confirmation`() {
        val saved = sugarTest(linde, "2026-07-01", gross = 1524, empty = 830, mites = 5)
        tests.sugarTests.value = listOf(saved)
        val viewModel = viewModel(id = saved.meta.id, colonyId = null)

        assertEquals(SugarTestForm(date = saved.date, gross = "152.4", empty = "83.0", mites = "5"), viewModel.state.value.form)
        viewModel.update(viewModel.state.value.form.copy(mites = "9"))
        viewModel.save()
        assertEquals(9, tests.sugarTests.value.single().mites)

        val again = viewModel(id = saved.meta.id, colonyId = null)
        again.requestDelete()
        again.confirmDelete()
        assertTrue(tests.sugarTests.value.isEmpty())
        assertTrue(again.state.value.closed)
    }
}
