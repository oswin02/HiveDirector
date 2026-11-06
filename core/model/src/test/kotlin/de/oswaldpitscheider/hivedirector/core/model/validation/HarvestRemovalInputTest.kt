package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AMOUNT_NOT_POSITIVE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.COMBS_OUT_OF_RANGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NUMBER_INVALID_FORMAT
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.REMOVAL_AMOUNT_MISSING
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class HarvestRemovalInputTest {

    private val today = LocalDate.of(2026, 7, 10)
    private val colony = UUID.randomUUID()
    private val weight = Grams(2_250)

    private fun input(combs: String = "", kg: String = "", date: LocalDate = today) =
        HarvestRemovalInput(colony, date, combs, kg, honeyType = " Linden ", personId = null)

    @Test
    fun `HV-13 HV-17 the combs times the weight of a full honey comb are the estimate`() {
        val removal = input(combs = "6").toEntity(testMeta(), today, weight).valid()

        assertEquals(listOf(6, Grams(13_500), false), listOf(removal.combs, removal.amount, removal.amountEntered))
        assertEquals("Linden", removal.honeyType)
    }

    @Test
    fun `HV-17 without a weight the removal keeps its combs and has no estimate`() {
        val removal = input(combs = "6").toEntity(testMeta(), today, null).valid()

        assertEquals(6, removal.combs)
        assertNull(removal.amount)
        assertFalse(removal.amountEntered)
    }

    @Test
    fun `HV-13 an amount weighed in kg is taken as it is, and beats the combs`() {
        val removal = input(combs = "6", kg = "11,5").toEntity(testMeta(), today, weight).valid()

        assertEquals(listOf(Grams(11_500), true), listOf(removal.amount, removal.amountEntered))
        assertEquals(6, removal.combs)
        val onlyKg = input(kg = "12.25").toEntity(testMeta(), today, null).valid()
        assertNull(onlyKg.combs)
        assertEquals(Grams(12_250), onlyKg.amount)
        assertTrue(onlyKg.amountEntered)
    }

    @Test
    fun `HV-13 combs or kg must be given, the combs are 1 to 99, the kg greater than 0`() {
        input().toEntity(testMeta(), today, weight).assertRejectedWithExactly(REMOVAL_AMOUNT_MISSING)
        input(combs = "0").toEntity(testMeta(), today, weight).assertRejectedWithExactly(COMBS_OUT_OF_RANGE)
        input(combs = "100").toEntity(testMeta(), today, weight).assertRejectedWithExactly(COMBS_OUT_OF_RANGE)
        input(combs = "viele").toEntity(testMeta(), today, weight).assertRejectedWithExactly(NUMBER_INVALID_FORMAT)
        input(kg = "0").toEntity(testMeta(), today, weight).assertRejectedWithExactly(AMOUNT_NOT_POSITIVE)
        input(combs = "99").toEntity(testMeta(), today, weight).valid()
    }

    @Test
    fun `HV-13 the date is not in the future`() {
        input(combs = "3", date = today.plusDays(1)).toEntity(testMeta(), today, weight).assertRejectedWithExactly(DATE_IN_FUTURE)
        input(combs = "3", date = today).toEntity(testMeta(), today, weight).valid()
    }

    @Test
    fun `HV-13 the honey type is optional`() {
        val removal = HarvestRemovalInput(colony, today, "3", "", honeyType = " ", personId = null).toEntity(testMeta(), today, weight).valid()

        assertNull(removal.honeyType)
    }
}
