package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

// BT-09, BT-10: the fields of the Varroa tests.
class VarroaTestInputTest {

    private val colony = UUID.randomUUID()

    private fun needle(tested: Int = 100, cleared: Int = 80) = NeedleTestInput(colony, TODAY, tested, cleared)

    private fun sugar(gross: Int = 1524, empty: Int = 830, mites: Int = 5) = SugarTestInput(colony, TODAY, gross, empty, mites)

    @Test
    fun `BT-09 a needle test proposes 100 cells and keeps what was entered`() {
        assertEquals(100, NeedleTestInput(colony, TODAY).cellsTested)
        val test = needle(tested = 50, cleared = 50).toEntity(testMeta(), TODAY).valid()
        assertEquals(colony, test.colonyId)
        assertEquals(50, test.cellsCleared)
    }

    @Test
    fun `BT-09 the cleared cells cannot exceed the cells tested`() {
        needle(cleared = 101).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.NEEDLE_CELLS_CLEARED_OUT_OF_RANGE)
        needle(cleared = -1).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.NEEDLE_CELLS_CLEARED_OUT_OF_RANGE)
        needle(cleared = 100).toEntity(testMeta(), TODAY).valid()
    }

    @Test
    fun `BT-09 at least one cell is tested and the date is not in the future`() {
        needle(tested = 0, cleared = 0).toEntity(testMeta(), TODAY).assertRejectedWith(ValidationError.NEEDLE_CELLS_TESTED_INVALID)
        NeedleTestInput(colony, TODAY.plusDays(1)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.DATE_IN_FUTURE)
    }

    @Test
    fun `BT-10 a powdered sugar test keeps the weights and the mites`() {
        val test = sugar().toEntity(testMeta(), TODAY).valid()
        assertEquals(1524, test.grossWeightTenths)
        assertEquals(830, test.emptyWeightTenths)
        assertEquals(5, test.mites)
    }

    @Test
    fun `BT-10 a gross weight below the empty weight is rejected`() {
        sugar(gross = 829).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.SUGAR_GROSS_BELOW_EMPTY)
        sugar(gross = 830).toEntity(testMeta(), TODAY).valid()
    }

    @Test
    fun `BT-10 weights and mites cannot be negative and the date is not in the future`() {
        sugar(gross = 0, empty = 0).toEntity(testMeta(), TODAY).assertRejectedWith(ValidationError.SUGAR_WEIGHT_INVALID)
        sugar(empty = -1).toEntity(testMeta(), TODAY).assertRejectedWith(ValidationError.SUGAR_WEIGHT_INVALID)
        sugar(mites = -1).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.SUGAR_MITES_INVALID)
        SugarTestInput(colony, TODAY.plusDays(1), 1524, 830, 5).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ValidationError.DATE_IN_FUTURE)
    }
}
