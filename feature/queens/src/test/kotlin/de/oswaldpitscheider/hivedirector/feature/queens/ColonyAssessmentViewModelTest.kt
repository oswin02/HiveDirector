package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.testing.FakeBreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePremiumAccess
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.assessment
import de.oswaldpitscheider.hivedirector.core.testing.colony
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// BT-06, BT-07: the assessment section of the colony.
class ColonyAssessmentViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val assessments = FakeBreedingAssessmentRepository()
    private val premium = FakePremiumAccess()
    private val linde = colony("Linde")
    private val other = colony("Akazie")

    @Test
    fun `BT-06 BT-07 the colony lists its assessments newest year first, each with its winter hardiness`() {
        assessments.assessments.value = listOf(
            assessment(linde, 2024, winteringIn = 8, winteringOut = 6),
            assessment(linde, 2025, winteringIn = 9),
            assessment(other, 2025, winteringIn = 9, winteringOut = 9),
        )

        val rows = ColonyAssessmentViewModel(linde.meta.id, assessments, premium, TEST_CLOCK, TEST_ZONE).state.value.rows

        assertEquals(listOf(2025, 2024), rows.map { it.assessment.year })
        assertNull(rows[0].hardiness)
        assertEquals(3, rows[1].hardiness?.score)
        assertEquals(0.75, rows[1].hardiness?.quotient)
    }

    @Test
    fun `BT-06 a colony without an assessment lists none`() {
        assessments.assessments.value = listOf(assessment(other, 2025))

        assertEquals(emptyList<Any>(), ColonyAssessmentViewModel(linde.meta.id, assessments, premium, TEST_CLOCK, TEST_ZONE).state.value.rows)
    }

    @Test
    fun `BT-06 an earlier year with an in-wintering and no out-wintering is flagged as open, this year and complete ones are not`() {
        assessments.assessments.value = listOf(
            assessment(linde, 2026, winteringIn = 9),
            assessment(linde, 2025, winteringIn = 9),
            assessment(linde, 2024, winteringIn = 9, winteringOut = 7),
            assessment(linde, 2023),
        )

        val rows = ColonyAssessmentViewModel(linde.meta.id, assessments, premium, TEST_CLOCK, TEST_ZONE).state.value.rows

        // Today is 31 October 2026: the spring after the in-wintering of 2026 has not come yet.
        assertEquals(listOf(2026 to false, 2025 to true, 2024 to false, 2023 to false), rows.map { it.assessment.year to it.outWinteringOpen })
    }

    @Test
    fun `QN-17 a closed gate keeps the assessments in view but stops adding`() {
        assessments.assessments.value = listOf(assessment(linde, 2025, winteringIn = 9))
        val viewModel = ColonyAssessmentViewModel(linde.meta.id, assessments, premium, TEST_CLOCK, TEST_ZONE)
        assertTrue(viewModel.state.value.canAdd)

        premium.open.value = false

        assertFalse(viewModel.state.value.canAdd)
        assertEquals(1, viewModel.state.value.rows.size)
    }
}
