package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HiveTypePrefixesTest {

    @Test
    fun `HT-14 the predefined types have their default prefixes`() {
        assertEquals(
            listOf("DA-", "ZA-", "DN-", "LA-", "AB-", "BK-"),
            listOf(HiveType.DADANT, HiveType.ZANDER, HiveType.DEUTSCH_NORMALMASS, HiveType.LANGSTROTH, HiveType.NUCLEUS_BOX, HiveType.MATING_NUC)
                .map { HiveTypePrefixes.of(it, null) },
        )
    }

    @Test
    fun `HT-14 a changed prefix of a predefined type wins over its default`() {
        val setting = HiveTypeSetting(testMeta(), HiveType.DADANT, prefix = "D-")

        assertEquals("D-", HiveTypePrefixes.of(HiveType.DADANT, setting))
        assertEquals("DA-", HiveTypePrefixes.of(HiveType.DADANT, HiveTypeSetting(testMeta(), HiveType.DADANT)))
    }

    @Test
    fun `HT-14 HV-28 a new type is offered the first two characters of its name in capitals`() {
        assertEquals("WA-", HiveTypePrefixes.suggest("Warré"))
        assertEquals("FA-", HiveTypePrefixes.suggest("  fass "))
        assertEquals("K-", HiveTypePrefixes.suggest("K"))
    }

    @Test
    fun `HT-14 an own type uses its prefix, or the suggestion when it has none`() {
        assertEquals("W-", HiveTypePrefixes.of(OwnHiveType(testMeta(), "Warré", prefix = "W-")))
        assertEquals("WA-", HiveTypePrefixes.of(OwnHiveType(testMeta(), "Warré")))
    }
}
