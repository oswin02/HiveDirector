package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeBreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.assessment
import de.oswaldpitscheider.hivedirector.core.testing.colony
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

// BT-06, BT-07: the form of a yearly assessment.
class AssessmentEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val assessments = FakeBreedingAssessmentRepository()
    private val linde = colony("Linde")

    private fun viewModel(id: UUID? = null, colonyId: UUID? = linde.meta.id, step: AssessmentStep = AssessmentStep.ALL, year: Int? = null) =
        AssessmentEditViewModel(id, colonyId, step, year, assessments, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `BT-06 a new assessment starts with this year and offers the last years`() {
        val state = viewModel().state.value

        assertEquals(TODAY.year, state.form.year)
        assertEquals((TODAY.year downTo TODAY.year - 5).toList(), state.years)
        assertNull(state.hardiness)
    }

    @Test
    fun `BT-07 the winter hardiness shows while both bee street numbers are typed`() {
        val viewModel = viewModel()

        viewModel.update(viewModel.state.value.form.copy(winteringIn = "8", winteringOut = "6"))

        assertEquals(3, viewModel.state.value.hardiness?.score)
        viewModel.update(viewModel.state.value.form.copy(winteringOut = ""))
        assertNull(viewModel.state.value.hardiness)
    }

    @Test
    fun `BT-06 the assessment is saved with its values and the form closes`() {
        val viewModel = viewModel()

        viewModel.update(AssessmentForm(year = 2025, springDevelopment = 7, earlyFlowStrength = 5, winteringIn = "9", winteringOut = "7"))
        viewModel.save()

        val saved = assessments.assessments.value.single()
        assertEquals(listOf(linde.meta.id, 2025, 7, 5, 9, 7), listOf(saved.colonyId, saved.year, saved.springDevelopment?.halves, saved.earlyFlowStrength?.halves, saved.winteringIn, saved.winteringOut))
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `BT-06 bee streets above 30 or not whole are rejected at their fields, and a second assessment of the year too`() {
        val viewModel = viewModel()

        viewModel.update(AssessmentForm(year = 2025, winteringIn = "31", winteringOut = "1,5"))
        viewModel.save()
        assertEquals(
            mapOf(AssessmentField.WINTERING_IN to ValidationError.ASSESSMENT_STREETS_OUT_OF_RANGE, AssessmentField.WINTERING_OUT to ValidationError.NUMBER_INVALID_FORMAT),
            viewModel.state.value.errors,
        )
        assertFalse(viewModel.state.value.closed)

        assessments.assessments.value = listOf(assessment(linde, 2025))
        val second = viewModel()
        second.update(AssessmentForm(year = 2025))
        second.save()
        assertEquals(mapOf(AssessmentField.YEAR to ValidationError.ASSESSMENT_YEAR_TAKEN), second.state.value.errors)
    }

    @Test
    fun `BT-06 a saved assessment is shown in the form, can be changed and is deleted after confirmation`() {
        val saved = assessment(linde, 2025, winteringIn = 9, winteringOut = 7)
        assessments.assessments.value = listOf(saved)
        val viewModel = viewModel(id = saved.meta.id, colonyId = null)

        assertEquals(AssessmentForm(year = 2025, winteringIn = "9", winteringOut = "7"), viewModel.state.value.form)
        viewModel.update(viewModel.state.value.form.copy(winteringOut = "5"))
        viewModel.save()
        assertEquals(5, assessments.assessments.value.single().winteringOut)

        val again = viewModel(id = saved.meta.id, colonyId = null)
        again.requestDelete()
        assertTrue(again.state.value.confirmingDelete)
        again.confirmDelete()
        assertTrue(assessments.assessments.value.isEmpty())
        assertTrue(again.state.value.closed)
    }

    @Test
    fun `a missing assessment closes the form`() {
        assertTrue(viewModel(id = UUID.randomUUID(), colonyId = null).state.value.closed)
    }

    @Test
    fun `BT-06 the way spring makes the assessment of this year with the two scores and nothing else`() {
        val viewModel = viewModel(step = AssessmentStep.SPRING, year = 2026)

        assertEquals(AssessmentStep.SPRING, viewModel.state.value.step)
        assertEquals(2026, viewModel.state.value.form.year)
        viewModel.update(viewModel.state.value.form.copy(springDevelopment = 7, earlyFlowStrength = 6))
        viewModel.save()

        val saved = assessments.assessments.value.single()
        assertEquals(listOf(linde.meta.id, 2026, 7, 6, null, null), listOf(saved.colonyId, saved.year, saved.springDevelopment?.halves, saved.earlyFlowStrength?.halves, saved.winteringIn, saved.winteringOut))
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `BT-06 a way adds its values to the assessment of the year that exists and keeps the others`() {
        assessments.assessments.value = listOf(assessment(linde, 2026, winteringIn = 9))
        val viewModel = viewModel(step = AssessmentStep.SPRING, year = 2026)

        assertFalse(viewModel.state.value.isNew)
        assertEquals("9", viewModel.state.value.form.winteringIn)
        viewModel.update(viewModel.state.value.form.copy(springDevelopment = 8))
        viewModel.save()

        val saved = assessments.assessments.value.single()
        assertEquals(listOf(8, 9), listOf(saved.springDevelopment?.halves, saved.winteringIn))
    }

    @Test
    fun `BT-06 BT-07 the way out-wintering of an open assessment adds the bee streets and shows the winter hardiness`() {
        val open = assessment(linde, 2025, winteringIn = 8)
        assessments.assessments.value = listOf(open)
        val viewModel = viewModel(id = open.meta.id, colonyId = null, step = AssessmentStep.OUT)

        assertEquals(AssessmentStep.OUT, viewModel.state.value.step)
        viewModel.update(viewModel.state.value.form.copy(winteringOut = "6"))
        assertEquals(3, viewModel.state.value.hardiness?.score)
        viewModel.save()

        assertEquals(listOf(8, 6), assessments.assessments.value.single().let { listOf(it.winteringIn, it.winteringOut) })
    }

    @Test
    fun `BT-06 a way for a year without an assessment is new, one for a saved assessment is not`() {
        assertTrue(viewModel(step = AssessmentStep.IN, year = 2026).state.value.isNew)
        assessments.assessments.value = listOf(assessment(linde, 2026))
        assertFalse(viewModel(step = AssessmentStep.IN, year = 2026).state.value.isNew)
    }
}
