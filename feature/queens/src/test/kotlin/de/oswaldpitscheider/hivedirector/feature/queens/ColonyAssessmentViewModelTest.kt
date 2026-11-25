package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.testing.FakeBreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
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

// BT-06, BT-07, BT-12: the assessment section of the colony with its exclusion from breeding.
class ColonyAssessmentViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val assessments = FakeBreedingAssessmentRepository()
    private val view = FakeViewMode()
    private val linde = colony("Linde")
    private val other = colony("Akazie")
    private val colonies = FakeColonyRepository().apply { colonies.value = listOf(linde, other) }

    @Test
    fun `BT-06 BT-07 the colony lists its assessments newest year first, each with its winter hardiness`() {
        assessments.assessments.value = listOf(
            assessment(linde, 2024, winteringIn = 8, winteringOut = 6),
            assessment(linde, 2025, winteringIn = 9),
            assessment(other, 2025, winteringIn = 9, winteringOut = 9),
        )

        val rows = ColonyAssessmentViewModel(linde.meta.id, assessments, colonies, view, TEST_CLOCK, TEST_ZONE).state.value.rows

        assertEquals(listOf(2025, 2024), rows.map { it.assessment.year })
        assertNull(rows[0].hardiness)
        assertEquals(3, rows[1].hardiness?.score)
        assertEquals(0.75, rows[1].hardiness?.quotient)
    }

    @Test
    fun `BT-06 a colony without an assessment lists none`() {
        assessments.assessments.value = listOf(assessment(other, 2025))

        assertEquals(emptyList<Any>(), ColonyAssessmentViewModel(linde.meta.id, assessments, colonies, view, TEST_CLOCK, TEST_ZONE).state.value.rows)
    }

    @Test
    fun `BT-06 an earlier year with an in-wintering and no out-wintering is flagged as open, this year and complete ones are not`() {
        assessments.assessments.value = listOf(
            assessment(linde, 2026, winteringIn = 9),
            assessment(linde, 2025, winteringIn = 9),
            assessment(linde, 2024, winteringIn = 9, winteringOut = 7),
            assessment(linde, 2023),
        )

        val rows = ColonyAssessmentViewModel(linde.meta.id, assessments, colonies, view, TEST_CLOCK, TEST_ZONE).state.value.rows

        // Today is 31 October 2026: the spring after the in-wintering of 2026 has not come yet.
        assertEquals(listOf(2026 to false, 2025 to true, 2024 to false, 2023 to false), rows.map { it.assessment.year to it.outWinteringOpen })
    }

    @Test
    fun `QN-17 BU-02 the simplified view hides the assessment section, the assessments stay`() {
        assessments.assessments.value = listOf(assessment(linde, 2025, winteringIn = 9))
        val viewModel = ColonyAssessmentViewModel(linde.meta.id, assessments, colonies, view, TEST_CLOCK, TEST_ZONE)
        assertTrue(viewModel.state.value.extended)

        view.extended.value = false

        assertFalse(viewModel.state.value.extended)
        assertEquals(1, viewModel.state.value.rows.size)
    }

    @Test
    fun `BT-12 the colony is marked as excluded from breeding in the assessment section, and the beekeeper removes the mark`() {
        val viewModel = ColonyAssessmentViewModel(linde.meta.id, assessments, colonies, view, TEST_CLOCK, TEST_ZONE)
        assertNull(viewModel.state.value.exclusion)

        viewModel.setExclusion(BreedingExclusion.CHALKBROOD)
        assertEquals(BreedingExclusion.CHALKBROOD, viewModel.state.value.exclusion)

        viewModel.setExclusion(null)
        assertNull(viewModel.state.value.exclusion)
    }

    @Test
    fun `BT-12 QN-17 the simplified view does not change the exclusion`() {
        val viewModel = ColonyAssessmentViewModel(linde.meta.id, assessments, colonies, view, TEST_CLOCK, TEST_ZONE)

        view.extended.value = false
        viewModel.setExclusion(BreedingExclusion.OTHER)

        assertNull(colonies.colonies.value.single { it.meta.id == linde.meta.id }.breedingExclusion)
    }

    private fun viewModel() = ColonyAssessmentViewModel(linde.meta.id, assessments, colonies, view, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `BT-06 the way out-wintering is for the latest year with an open out-wintering, otherwise for last year`() {
        assertEquals(TODAY.year, viewModel().state.value.thisYear)
        assertEquals(TODAY.year - 1, viewModel().state.value.outWinteringYear)

        assessments.assessments.value = listOf(
            assessment(linde, TODAY.year - 1, winteringIn = 9, winteringOut = 7),
            assessment(linde, TODAY.year - 2, winteringIn = 9),
        )
        assertEquals(TODAY.year - 2, viewModel().state.value.outWinteringYear)

        assessments.assessments.value = assessments.assessments.value + assessment(linde, TODAY.year - 1, winteringIn = 9).copy(winteringOut = null)
        assertEquals(TODAY.year - 1, viewModel().state.value.outWinteringYear)
    }
}
