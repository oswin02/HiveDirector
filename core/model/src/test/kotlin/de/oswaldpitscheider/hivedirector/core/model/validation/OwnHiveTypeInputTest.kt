package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_TOO_LONG
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AMOUNT_INVALID_FORMAT
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AMOUNT_NOT_POSITIVE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.WEIGHT_TOO_MANY_DECIMALS
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OwnHiveTypeInputTest {

    @Test
    fun `HT-04 QR-41 an own type has a trimmed name of 1 to 20 characters`() {
        assertEquals("Warré", OwnHiveTypeInput(" Warré ").toEntity(testMeta()).valid().name)
        OwnHiveTypeInput("x".repeat(20)).toEntity(testMeta()).valid()
        OwnHiveTypeInput(" ").toEntity(testMeta()).assertRejectedWithExactly(NAME_MISSING)
        OwnHiveTypeInput("x".repeat(21)).toEntity(testMeta()).assertRejectedWithExactly(NAME_TOO_LONG)
    }

    @Test
    fun `HT-10 an own type keeps its colour`() {
        assertEquals(LabelColour.OLIVE, OwnHiveTypeInput("Warré", LabelColour.OLIVE).toEntity(testMeta()).valid().colour)
    }

    @Test
    fun `HV-20 the weight of a full honey comb is in kg with up to two decimals, comma or point, and may be left empty`() {
        assertEquals(Grams(2_500), OwnHiveTypeInput("Warré", combWeightKg = "2,5").toEntity(testMeta()).valid().combWeight)
        assertEquals(Grams(2_550), OwnHiveTypeInput("Warré", combWeightKg = " 2.55 ").toEntity(testMeta()).valid().combWeight)
        assertNull(OwnHiveTypeInput("Warré", combWeightKg = " ").toEntity(testMeta()).valid().combWeight)
        OwnHiveTypeInput("Warré", combWeightKg = "2,555").toEntity(testMeta()).assertRejectedWithExactly(WEIGHT_TOO_MANY_DECIMALS)
        OwnHiveTypeInput("Warré", combWeightKg = "0").toEntity(testMeta()).assertRejectedWithExactly(AMOUNT_NOT_POSITIVE)
        OwnHiveTypeInput("Warré", combWeightKg = "viel").toEntity(testMeta()).assertRejectedWithExactly(AMOUNT_INVALID_FORMAT)
    }

    @Test
    fun `HT-12 honey can be removed from an own type unless it is switched off`() {
        assertTrue(OwnHiveTypeInput("Warré").toEntity(testMeta()).valid().removalAllowed)
        assertFalse(OwnHiveTypeInput("Warré", removalAllowed = false).toEntity(testMeta()).valid().removalAllowed)
    }
}
