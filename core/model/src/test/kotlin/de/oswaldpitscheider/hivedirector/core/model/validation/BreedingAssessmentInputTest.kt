package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.UUID

// BT-06: the fields of the yearly assessment.
class BreedingAssessmentInputTest {

    private val colony = UUID.randomUUID()
    private val input = BreedingAssessmentInput(colony, 2025)

    @Test
    fun `BT-06 all values are optional, scores are kept as half points and bee streets as typed`() {
        val empty = input.toEntity(testMeta(), TODAY).valid()
        val full = input.copy(springDevelopment = 7, earlyFlowStrength = 5, winteringIn = 9, winteringOut = 7).toEntity(testMeta(), TODAY).valid()

        assertNull(empty.springDevelopment)
        assertNull(empty.winteringIn)
        assertEquals(listOf(7, 5, 9, 7), listOf(full.springDevelopment?.halves, full.earlyFlowStrength?.halves, full.winteringIn, full.winteringOut))
        assertEquals(colony, full.colonyId)
        assertEquals(2025, full.year)
    }

    @Test
    fun `BT-06 a score outside 1 to 4, bee streets outside 0 to 30 and a year outside 2000 to now are rejected`() {
        input.copy(springDevelopment = 9).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.TRAIT_OUT_OF_RANGE)
        input.copy(earlyFlowStrength = 1).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.TRAIT_OUT_OF_RANGE)
        input.copy(winteringIn = 31).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.ASSESSMENT_STREETS_OUT_OF_RANGE)
        input.copy(winteringOut = -1).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.ASSESSMENT_STREETS_OUT_OF_RANGE)
        input.copy(year = 1999).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.ASSESSMENT_YEAR_OUT_OF_RANGE)
        input.copy(year = TODAY.year + 1).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.ASSESSMENT_YEAR_OUT_OF_RANGE)
        input.copy(year = TODAY.year, winteringOut = 0).toEntity(testMeta(), TODAY).valid()
    }
}
