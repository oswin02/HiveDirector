package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// SA-10: a correction of the honey stock.
class HoneyCorrectionInputTest {

    private val today = LocalDate.of(2026, 11, 17)
    private val batch = UUID(0, 5)

    private fun input(jarGrams: Int? = null, jars: Int? = null, grams: Int? = null, date: LocalDate = today, batchId: UUID? = batch) =
        HoneyCorrectionInput(batchId, date, jarGrams, jars, grams, HoneyCorrectionReason.BREAKAGE, " heruntergefallen ")

    @Test
    fun `SA-10 a correction is jars of a size or loose grams, with a reason and notes`() {
        val jars = input(jarGrams = 500, jars = 2).toEntity(testMeta(), today).valid()
        assertEquals(listOf(500, 2, null, "heruntergefallen"), listOf(jars.jarGrams, jars.jars, jars.grams, jars.notes))

        val loose = input(grams = 1_500).toEntity(testMeta(), today).valid()
        assertEquals(listOf(null, null, 1_500), listOf(loose.jarGrams, loose.jars, loose.grams))
        assertNull(HoneyCorrectionInput(batch, today, null, null, 100, HoneyCorrectionReason.LOSS, "  ").toEntity(testMeta(), today).valid().notes)
    }

    @Test
    fun `SA-10 an inventory that found more has negative jars or grams`() {
        input(jarGrams = 500, jars = -3).toEntity(testMeta(), today).valid()
        input(grams = -800).toEntity(testMeta(), today).valid()
    }

    @Test
    fun `SA-10 jars with a size or grams, exactly one of them and never zero`() {
        input().toEntity(testMeta(), today).assertRejectedWithExactly(ValidationError.CORRECTION_AMOUNT_INVALID)
        input(jarGrams = 500, jars = 2, grams = 100).toEntity(testMeta(), today).assertRejectedWithExactly(ValidationError.CORRECTION_AMOUNT_INVALID)
        input(jarGrams = 500, jars = 0).toEntity(testMeta(), today).assertRejectedWithExactly(ValidationError.CORRECTION_AMOUNT_INVALID)
        input(grams = 0).toEntity(testMeta(), today).assertRejectedWithExactly(ValidationError.CORRECTION_AMOUNT_INVALID)
        input(jars = 2).toEntity(testMeta(), today).assertRejectedWithExactly(ValidationError.CORRECTION_AMOUNT_INVALID)
        input(jarGrams = 0, jars = 2).toEntity(testMeta(), today).assertRejectedWithExactly(ValidationError.JAR_SIZE_INVALID)
    }

    @Test
    fun `SA-10 the date is not in the future and a batch is named`() {
        input(grams = 100, date = today.plusDays(1)).toEntity(testMeta(), today).assertRejectedWithExactly(ValidationError.DATE_IN_FUTURE)
        input(grams = 100, batchId = null).toEntity(testMeta(), today).assertRejectedWithExactly(ValidationError.BATCH_NOT_FOUND)
    }
}
