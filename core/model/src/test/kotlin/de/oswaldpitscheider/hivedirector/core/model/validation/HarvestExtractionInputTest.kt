package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AMOUNT_INVALID_FORMAT
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.AMOUNT_NOT_POSITIVE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class HarvestExtractionInputTest {

    private val today = LocalDate.of(2026, 7, 12)
    private val batch = UUID.randomUUID()

    private val person = UUID.randomUUID()

    private fun input(kg: String = "38,5", date: LocalDate = today) = HarvestExtractionInput(batch, date, person, kg)

    @Test
    fun `HV-22 an extraction has a date, a person and an amount in kg`() {
        val extraction = input().toEntity(testMeta(), today).valid()

        assertEquals(listOf(batch, today, person, Grams(38_500)), listOf(extraction.batchId, extraction.date, extraction.personId, extraction.amount))
    }

    @Test
    fun `HV-22 the date is not in the future, the amount is a positive kg amount`() {
        input(date = today.plusDays(1)).toEntity(testMeta(), today).assertRejectedWithExactly(DATE_IN_FUTURE)
        input(kg = "").toEntity(testMeta(), today).assertRejectedWithExactly(AMOUNT_INVALID_FORMAT)
        input(kg = "0").toEntity(testMeta(), today).assertRejectedWithExactly(AMOUNT_NOT_POSITIVE)
    }
}
