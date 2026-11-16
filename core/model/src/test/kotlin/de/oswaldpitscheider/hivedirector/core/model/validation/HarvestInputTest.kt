package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AMOUNT_INVALID_FORMAT
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AMOUNT_NOT_POSITIVE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AMOUNT_TOO_LARGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AMOUNT_TOO_MANY_DECIMALS
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.BATCH_CODE_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID

class HarvestInputTest {

    private val batchId = UUID(0, 1)

    @ParameterizedTest
    @CsvSource(
        "'12,5', 12500",
        "'12.5', 12500",
        "'0,001', 1",
        "'3', 3000",
        "' 2,25 ', 2250",
        "'1.234', 1234",
    )
    fun `HV-04 kg with up to three decimals are stored as whole grams`(text: String, grams: Int) {
        assertEquals(Grams(grams), parseKilograms(text).valid())
    }

    @ParameterizedTest
    @ValueSource(strings = ["1,2345", "0.0001"])
    fun `HV-04 more than three decimals are rejected`(text: String) {
        parseKilograms(text).assertRejectedWithExactly(AMOUNT_TOO_MANY_DECIMALS)
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "0,000"])
    fun `HV-04 an amount of zero is rejected`(text: String) {
        parseKilograms(text).assertRejectedWithExactly(AMOUNT_NOT_POSITIVE)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "abc", "-1", "1,", ",5", "1.000,5", "1 000", "1e3"])
    fun `HV-04 text that is not an amount is rejected`(text: String) {
        parseKilograms(text).assertRejectedWithExactly(AMOUNT_INVALID_FORMAT)
    }

    @Test
    fun `an amount that does not fit into grams is rejected`() {
        parseKilograms("2147484").assertRejectedWithExactly(AMOUNT_TOO_LARGE)
    }

    @Test
    fun `HV-04 a harvest entry stores the amount in grams`() {
        val entry = HarvestEntryInput(batchId = batchId, amountKg = "12,5").toEntity(testMeta()).valid()

        assertEquals(Grams(12_500), entry.amount)
    }

    @Test
    fun `HV-04 a harvest entry with an invalid amount is rejected`() {
        HarvestEntryInput(batchId = batchId, amountKg = "0").toEntity(testMeta())
            .assertRejectedWithExactly(AMOUNT_NOT_POSITIVE)
    }

    @Test
    fun `a blank batch code is rejected`() {
        HarvestBatchInput(code = "  ", date = TODAY).toEntity(testMeta(), TODAY).assertRejectedWithExactly(BATCH_CODE_MISSING)
    }

    @Test
    fun `HV-11 an extraction date in the future is rejected, today is accepted`() {
        HarvestBatchInput(code = "A", date = TODAY.plusDays(1)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(DATE_IN_FUTURE)
        HarvestBatchInput(code = "A", date = TODAY).toEntity(testMeta(), TODAY).valid()
    }

    @Test
    fun `batch text fields are trimmed and blank text becomes null`() {
        val batch = HarvestBatchInput(code = " 2026-07-A ", date = TODAY, honeyType = " Forest ", notes = " ")
            .toEntity(testMeta(), TODAY).valid()

        assertEquals("2026-07-A", batch.code)
        assertEquals("Forest", batch.honeyType)
        assertNull(batch.notes)
    }

    @Test
    fun `HQ-01 a batch has an optional quality class and the switch of the quality mark, off by default`() {
        val plain = HarvestBatchInput(code = "L26A01", date = TODAY).toEntity(testMeta(), TODAY).valid()
        assertNull(plain.qualityClass)
        assertEquals(false, plain.qualityMark)

        val marked = HarvestBatchInput(
            code = "L26A02",
            date = TODAY,
            qualityClass = QualityClass.HONEYDEW,
            qualityMark = true,
        ).toEntity(testMeta(), TODAY).valid()
        assertEquals(QualityClass.HONEYDEW, marked.qualityClass)
        assertEquals(true, marked.qualityMark)
    }

    @Test
    fun `HQ-01 the form of an existing batch starts with all its values, the quality class and the mark among them`() {
        val batch = HarvestBatchInput(
            code = "L26A03",
            date = TODAY.minusDays(3),
            extractorName = "Radial",
            honeyType = "Kastanie",
            notes = "trüb",
            containerId = UUID(0, 9),
            emptiedOn = TODAY,
            qualityClass = QualityClass.CHESTNUT,
            qualityMark = true,
        ).toEntity(testMeta(), TODAY).valid()

        assertEquals(batch, batch.toInput().toEntity(batch.meta, TODAY).valid())
    }
}
