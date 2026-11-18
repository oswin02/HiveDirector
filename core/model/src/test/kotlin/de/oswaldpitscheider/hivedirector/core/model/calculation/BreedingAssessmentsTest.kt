package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.util.UUID

// BT-06, BT-07: the winter hardiness and the id of an assessment.
class BreedingAssessmentsTest {

    @ParameterizedTest
    @CsvSource("8,8,1.0,4", "8,10,1.25,4", "8,7,0.88,4", "8,6,0.75,3", "8,5,0.63,3", "8,4,0.5,2", "8,3,0.38,2", "8,2,0.25,1", "8,0,0.0,1", "10,2,0.2,1")
    fun `BT-07 the quotient is out divided by in and the score is the nearest of 4, 3, 2 and 1`(inStreets: Int, outStreets: Int, quotient: Double, score: Int) {
        val hardiness = BreedingAssessments.winterHardiness(inStreets, outStreets)!!

        assertEquals(quotient, hardiness.quotient, 0.01)
        assertEquals(score, hardiness.score)
    }

    @Test
    fun `BT-07 without both values or with no bees at the in-wintering there is no quotient`() {
        assertNull(BreedingAssessments.winterHardiness(null, 4))
        assertNull(BreedingAssessments.winterHardiness(8, null))
        assertNull(BreedingAssessments.winterHardiness(0, 0))
    }

    @Test
    fun `BT-06 the id comes from colony and year, so every device makes the same one`() {
        val colony = UUID.randomUUID()

        assertEquals(BreedingAssessments.id(colony, 2025), BreedingAssessments.id(colony, 2025))
        assertNotEquals(BreedingAssessments.id(colony, 2025), BreedingAssessments.id(colony, 2026))
        assertNotEquals(BreedingAssessments.id(colony, 2025), BreedingAssessments.id(UUID.randomUUID(), 2025))
    }
}
