package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.END_BEFORE_START
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.PRODUCT_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.WITHDRAWAL_DAYS_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.WITHDRAWAL_DAYS_NEGATIVE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.UUID

class TreatmentInputTest {

    private val colonyId = UUID(0, 1)
    private val input = TreatmentInput(colonyId = colonyId, date = TODAY, product = "Oxalic acid", withdrawalDays = 0)

    @Test
    fun `RM-11 withdrawal days start empty`() {
        assertNull(TreatmentInput(colonyId = colonyId, date = TODAY).withdrawalDays)
    }

    @Test
    fun `RM-11 missing withdrawal days are rejected`() {
        input.copy(withdrawalDays = null).toEntity(testMeta(), TODAY).assertRejectedWithExactly(WITHDRAWAL_DAYS_MISSING)
    }

    @Test
    fun `RM-11 negative withdrawal days are rejected`() {
        input.copy(withdrawalDays = -1).toEntity(testMeta(), TODAY).assertRejectedWithExactly(WITHDRAWAL_DAYS_NEGATIVE)
    }

    @Test
    fun `RM-11 zero or more withdrawal days are accepted`() {
        assertEquals(0, input.toEntity(testMeta(), TODAY).valid().withdrawalDays)
        assertEquals(42, input.copy(withdrawalDays = 42).toEntity(testMeta(), TODAY).valid().withdrawalDays)
    }

    @Test
    fun `RM-14 a start date in the future is rejected`() {
        input.copy(date = TODAY.plusDays(1)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(DATE_IN_FUTURE)
    }

    @Test
    fun `RM-14 a start date today or earlier is accepted`() {
        input.copy(date = TODAY.minusDays(10)).toEntity(testMeta(), TODAY).valid()
    }

    @Test
    fun `RM-15 the end date is optional`() {
        assertNull(input.toEntity(testMeta(), TODAY).valid().endDate)
    }

    @Test
    fun `RM-15 an end date before the start date is rejected`() {
        input.copy(endDate = TODAY.minusDays(1)).toEntity(testMeta(), TODAY).assertRejectedWithExactly(END_BEFORE_START)
    }

    @Test
    fun `RM-15 an end date in the future is accepted`() {
        val treatment = input.copy(endDate = TODAY.plusDays(14)).toEntity(testMeta(), TODAY).valid()

        assertEquals(TODAY.plusDays(14), treatment.endDate)
    }

    @Test
    fun `a blank product is rejected`() {
        input.copy(product = " ").toEntity(testMeta(), TODAY).assertRejectedWithExactly(PRODUCT_MISSING)
    }

    @Test
    fun `text fields are trimmed and blank text becomes null`() {
        val treatment = input.copy(product = " Oxalic acid ", dose = " 50 ml ", notes = "").toEntity(testMeta(), TODAY).valid()

        assertEquals("Oxalic acid", treatment.product)
        assertEquals("50 ml", treatment.dose)
        assertNull(treatment.notes)
    }

    @Test
    fun `WA-02 a treatment keeps the person who did it`() {
        val person = UUID(0, 2)
        assertEquals(person, input.copy(personId = person).toEntity(testMeta(), TODAY).valid().personId)
        assertNull(input.toEntity(testMeta(), TODAY).valid().personId)
    }
}
