package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HoneyValue
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.ANALYSIS_EMPTY
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NUMBER_INVALID_FORMAT
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NUMBER_TOO_MANY_DECIMALS
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID

class HarvestAnalysisInputTest {

    private val batch = UUID.randomUUID()

    private fun input(values: Map<HoneyValue, String> = mapOf(HoneyValue.WATER to "17,2"), date: java.time.LocalDate = TODAY, lab: String = " Labor Laimburg ") =
        HarvestAnalysisInput(batchId = batch, date = date, lab = lab, values = values, notes = " ")

    @Test
    fun `HQ-03 an analysis has a date, a lab, the values typed and notes`() {
        val values = mapOf(
            HoneyValue.WATER to "17,2",
            HoneyValue.HMF to "4.5",
            HoneyValue.DIASTASE to "21",
            HoneyValue.SUGAR_SUM to "71,3",
            HoneyValue.SUCROSE to "0,8",
            HoneyValue.INSOLUBLE to "0,012",
            HoneyValue.FREE_ACIDS to "18",
            HoneyValue.CONDUCTIVITY to "0,35",
        )
        val analysis = input(values).toEntity(testMeta(), TODAY).valid()

        assertEquals(batch, analysis.batchId)
        assertEquals(TODAY, analysis.date)
        assertEquals("Labor Laimburg", analysis.lab)
        assertNull(analysis.notes)
        assertEquals(
            mapOf(
                HoneyValue.WATER to 17_200,
                HoneyValue.HMF to 4_500,
                HoneyValue.DIASTASE to 21_000,
                HoneyValue.SUGAR_SUM to 71_300,
                HoneyValue.SUCROSE to 800,
                HoneyValue.INSOLUBLE to 12,
                HoneyValue.FREE_ACIDS to 18_000,
                HoneyValue.CONDUCTIVITY to 350,
            ),
            analysis.values(),
        )
    }

    @Test
    fun `HQ-03 the values are optional, but one is needed`() {
        val analysis = input(mapOf(HoneyValue.HMF to "3", HoneyValue.WATER to " ")).toEntity(testMeta(), TODAY).valid()
        assertEquals(mapOf(HoneyValue.HMF to 3_000), analysis.values())

        input(emptyMap()).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ANALYSIS_EMPTY)
        input(mapOf(HoneyValue.WATER to "")).toEntity(testMeta(), TODAY).assertRejectedWithExactly(ANALYSIS_EMPTY)
    }

    @Test
    fun `HQ-03 the date is not in the future`() {
        input(date = TODAY.plusDays(1)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(DATE_IN_FUTURE)
    }

    @ParameterizedTest
    @CsvSource("'0', 0", "'0,001', 1", "'12.5', 12500", "' 3 ', 3000", "'100', 100000")
    fun `HQ-03 a value is a number of at least 0 with up to three decimals`(text: String, milli: Int) {
        assertEquals(milli, parseMilli(text).valid())
    }

    @Test
    fun `HQ-03 a blank value is no value`() {
        assertNull(parseMilli("  ").valid())
    }

    @ParameterizedTest
    @ValueSource(strings = ["-1", "1,2,3", "abc", "1e3"])
    fun `HQ-03 a value that is not a plain number is rejected`(text: String) {
        parseMilli(text).assertRejectedWithExactly(NUMBER_INVALID_FORMAT)
        input(mapOf(HoneyValue.HMF to text)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(NUMBER_INVALID_FORMAT)
    }

    @ParameterizedTest
    @CsvSource("'-0,5', -500", "'-1.25', -1250", "' -3 ', -3000", "'2', 2000", "'-0', 0")
    fun `SA-10 a signed value may carry a minus sign`(text: String, milli: Int) {
        assertEquals(milli, parseMilli(text, signed = true).valid())
    }

    @ParameterizedTest
    @ValueSource(strings = ["-", "--1", "- 1", "+1", "1-"])
    fun `SA-10 a signed value allows nothing but one leading minus sign`(text: String) {
        parseMilli(text, signed = true).assertRejectedWithExactly(NUMBER_INVALID_FORMAT)
    }

    @Test
    fun `HQ-03 more than three decimals are rejected`() {
        parseMilli("0,0001").assertRejectedWithExactly(NUMBER_TOO_MANY_DECIMALS)
    }
}
