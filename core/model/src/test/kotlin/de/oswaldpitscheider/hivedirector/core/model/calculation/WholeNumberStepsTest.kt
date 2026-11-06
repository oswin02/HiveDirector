package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WholeNumberStepsTest {

    private val combs = 1..99

    @Test
    fun `HV-13 plus and minus change the combs by one, an empty field starts at 1`() {
        assertEquals("1", WholeNumberSteps.step("", +1, combs))
        assertEquals("6", WholeNumberSteps.step("5", +1, combs))
        assertEquals("4", WholeNumberSteps.step("5", -1, combs))
        assertEquals("1", WholeNumberSteps.step("abc", +1, combs))
    }

    @Test
    fun `HV-13 the combs stay between 1 and 99, minus on an empty field changes nothing`() {
        assertEquals("99", WholeNumberSteps.step("99", +1, combs))
        assertEquals("1", WholeNumberSteps.step("1", -1, combs))
        assertEquals("", WholeNumberSteps.step("", -1, combs))
        assertEquals("1", WholeNumberSteps.step("0", +1, combs))
    }
}
