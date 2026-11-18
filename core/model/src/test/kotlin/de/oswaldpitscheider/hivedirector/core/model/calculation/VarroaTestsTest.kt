package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// BT-09, BT-10: the percentages of the Varroa tests.
class VarroaTestsTest {

    private val date = LocalDate.of(2026, 7, 1)

    private fun needle(tested: Int, cleared: Int) = NeedleTest(testMeta(), UUID.randomUUID(), date, tested, cleared)

    private fun sugar(gross: Int, empty: Int, mites: Int) = SugarTest(testMeta(), UUID.randomUUID(), date, gross, empty, mites)

    @Test
    fun `BT-09 the percentage cleared is the cleared cells of the tested cells`() {
        assertEquals(87.0, VarroaTests.clearedPercent(needle(100, 87)))
        assertEquals(66.7, VarroaTests.clearedPercent(needle(30, 20)))
        assertEquals(0.0, VarroaTests.clearedPercent(needle(100, 0)))
    }

    @Test
    fun `BT-10 the guide's example of 152,4 g, 83,0 g and 5 mites gives 0,7 percent`() {
        val test = sugar(gross = 1524, empty = 830, mites = 5)

        assertEquals(694, VarroaTests.beeWeightTenths(test))
        assertEquals(694, VarroaTests.bees(test))
        assertEquals(0.7, VarroaTests.infestationPercent(test))
    }
}
