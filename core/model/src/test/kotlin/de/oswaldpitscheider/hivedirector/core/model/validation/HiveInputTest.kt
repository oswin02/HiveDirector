package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.HIVE_NUMBER_CONTAINS_PIPE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.HIVE_NUMBER_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.HIVE_NUMBER_TOO_LONG
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class HiveInputTest {

    @ParameterizedTest
    @ValueSource(strings = ["V|1", "|", "HD|V-1|x"])
    fun `HM-11 hive number containing a pipe is rejected`(number: String) {
        HiveInput(number = number).toEntity(testMeta()).assertRejectedWithExactly(HIVE_NUMBER_CONTAINS_PIPE)
    }

    @Test
    fun `HM-17 hive number is trimmed`() {
        val hive = HiveInput(number = "  V-2026-014 ").toEntity(testMeta()).valid()

        assertEquals("V-2026-014", hive.number.value)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   "])
    fun `HM-17 empty hive number is rejected`(number: String) {
        HiveInput(number = number).toEntity(testMeta()).assertRejectedWithExactly(HIVE_NUMBER_MISSING)
    }

    @Test
    fun `HM-17 hive number with 1 or 32 characters after trimming is accepted`() {
        HiveInput(number = "7").toEntity(testMeta()).valid()
        HiveInput(number = " " + "x".repeat(32) + " ").toEntity(testMeta()).valid()
    }

    @Test
    fun `HM-17 hive number with more than 32 characters is rejected`() {
        HiveInput(number = "x".repeat(33)).toEntity(testMeta()).assertRejectedWithExactly(HIVE_NUMBER_TOO_LONG)
    }

    @Test
    fun `a new hive starts as active and text fields are normalised`() {
        val hive = HiveInput(number = "V-1", name = " Front row ", notes = "").toEntity(testMeta()).valid()

        assertEquals(HiveStatus.ACTIVE, hive.status)
        assertEquals("Front row", hive.name)
        assertNull(hive.notes)
    }

    @Test
    fun `HT-01 a hive has a predefined type, an own type or none, never both, and a new hive has none`() {
        val own = java.util.UUID.randomUUID()

        assertEquals(null, HiveInput(number = "V-1").toEntity(testMeta()).valid().type)
        assertEquals(HiveType.ZANDER, HiveInput(number = "V-1", type = HiveType.ZANDER).toEntity(testMeta()).valid().type)
        assertEquals(own, HiveInput(number = "V-1", ownTypeId = own).toEntity(testMeta()).valid().ownTypeId)
        HiveInput(number = "V-1", type = HiveType.ZANDER, ownTypeId = own).toEntity(testMeta()).assertRejectedWithExactly(ValidationError.HIVE_TWO_TYPES)
    }

    @Test
    fun `HT-02 the predefined types in their order, stored by a stable code`() {
        assertEquals(
            listOf("DADANT", "ZANDER", "DEUTSCH_NORMALMASS", "LANGSTROTH", "NUCLEUS_BOX", "MATING_NUC"),
            HiveType.entries.map { it.code },
        )
        assertEquals(HiveType.MATING_NUC, HiveType.fromCode("MATING_NUC"))
    }
}

