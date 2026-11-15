package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.JARS_INVALID
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.JAR_SIZE_INVALID
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.LABEL_NUMBERS_INCOMPLETE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.LABEL_NUMBERS_INVALID
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.LABEL_NUMBERS_ORDER
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.UUID

class HarvestFillingInputTest {

    private val batch = UUID.randomUUID()

    private fun input(jars: String = "40", from: String = "", to: String = "", size: String = "", date: java.time.LocalDate = TODAY) =
        HarvestFillingInput(batch, date, jars, from, to, size, " Honig ")

    @Test
    fun `HQ-07 a filling has a date, the number of jars, optional label numbers and jar size, and notes`() {
        val filling = input("40", "1001", "1040", "500").toEntity(testMeta(), TODAY).valid()

        assertEquals(listOf(batch, TODAY, 40, 1001, 1040, 500, "Honig"), listOf(filling.batchId, filling.date, filling.jars, filling.labelFrom, filling.labelTo, filling.jarGrams, filling.notes))
        assertEquals(40, filling.labelCount)
    }

    @Test
    fun `HQ-07 label numbers and jar size are optional`() {
        val filling = input("12").toEntity(testMeta(), TODAY).valid()

        assertEquals(listOf(null, null, null), listOf(filling.labelFrom, filling.labelTo, filling.jarGrams))
        assertNull(filling.labelCount)
    }

    @Test
    fun `HQ-07 the number of jars is a whole number from 1`() {
        input("").toEntity(testMeta(), TODAY).assertRejectedWithExactly(JARS_INVALID)
        input("0").toEntity(testMeta(), TODAY).assertRejectedWithExactly(JARS_INVALID)
        input("zwei").toEntity(testMeta(), TODAY).assertRejectedWithExactly(JARS_INVALID)
        input("-3").toEntity(testMeta(), TODAY).assertRejectedWithExactly(JARS_INVALID)
    }

    @Test
    fun `HQ-07 label numbers are given both or none, whole from 1, from not above to`() {
        input(from = "1001").toEntity(testMeta(), TODAY).assertRejectedWithExactly(LABEL_NUMBERS_INCOMPLETE)
        input(to = "1040").toEntity(testMeta(), TODAY).assertRejectedWithExactly(LABEL_NUMBERS_INCOMPLETE)
        input(from = "0", to = "5").toEntity(testMeta(), TODAY).assertRejectedWithExactly(LABEL_NUMBERS_INVALID)
        input(from = "a", to = "5").toEntity(testMeta(), TODAY).assertRejectedWithExactly(LABEL_NUMBERS_INVALID)
        input(from = "20", to = "10").toEntity(testMeta(), TODAY).assertRejectedWithExactly(LABEL_NUMBERS_ORDER)
        assertEquals(1, input(from = "7", to = "7").toEntity(testMeta(), TODAY).valid().labelCount)
    }

    @Test
    fun `HQ-07 the jar size is whole grams greater than 0, the date is not in the future`() {
        input(size = "0").toEntity(testMeta(), TODAY).assertRejectedWithExactly(JAR_SIZE_INVALID)
        input(size = "2,5").toEntity(testMeta(), TODAY).assertRejectedWithExactly(JAR_SIZE_INVALID)
        input(date = TODAY.plusDays(1)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(DATE_IN_FUTURE)
    }
}
