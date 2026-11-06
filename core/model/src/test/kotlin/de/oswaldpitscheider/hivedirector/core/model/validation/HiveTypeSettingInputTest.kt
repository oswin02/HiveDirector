package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_TOO_LONG
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.WEIGHT_TOO_MANY_DECIMALS
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class HiveTypeSettingInputTest {

    @Test
    fun `HT-11 a predefined type changes its name, colour, removal and comb weight, and leaves empty what keeps its default`() {
        val setting = HiveTypeSettingInput(HiveType.DADANT, " Dadant 12 ", LabelColour.TEAL, false, "2,25").toEntity(testMeta()).valid()
        assertEquals("Dadant 12", setting.name)
        assertEquals(LabelColour.TEAL, setting.colour)
        assertEquals(false, setting.removalAllowed)
        assertEquals(Grams(2_250), setting.combWeight)

        val unchanged = HiveTypeSettingInput(HiveType.ZANDER).toEntity(testMeta()).valid()
        assertNull(unchanged.name)
        assertNull(unchanged.colour)
        assertNull(unchanged.removalAllowed)
        assertNull(unchanged.combWeight)
    }

    @Test
    fun `HT-11 the name has 1 to 20 characters and the weight up to two decimals`() {
        assertNull(HiveTypeSettingInput(HiveType.DADANT, " ").toEntity(testMeta()).valid().name)
        HiveTypeSettingInput(HiveType.DADANT, "x".repeat(21)).toEntity(testMeta()).assertRejectedWithExactly(NAME_TOO_LONG)
        HiveTypeSettingInput(HiveType.DADANT, combWeightKg = "2,555").toEntity(testMeta()).assertRejectedWithExactly(WEIGHT_TOO_MANY_DECIMALS)
    }

    @Test
    fun `HT-11 the record of a type has the same id on every phone`() {
        assertEquals(HiveTypeSetting.idOf(HiveType.DADANT), HiveTypeSetting.idOf(HiveType.DADANT))
        assertEquals(HiveType.entries.size, HiveType.entries.map(HiveTypeSetting::idOf).toSet().size)
        assertNotEquals(HiveTypeSetting.idOf(HiveType.DADANT), HiveTypeSetting.idOf(HiveType.ZANDER))
    }
}
