package de.oswaldpitscheider.hivedirector.core.model.validation

import org.junit.jupiter.api.Assertions.assertTrue
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AdvanceLabelsInputTest {

    private fun numbers(vararg values: String) = values.map(::HiveNumber)

    @Test
    fun `QR-19 a prefix and a range give numbers with at least three digits`() {
        val labels = AdvanceLabelsInput(prefix = "V-", from = 1, to = 3).toLabels(existing = emptySet()).valid()

        assertEquals(numbers("V-001", "V-002", "V-003"), labels.numbers)
    }

    @Test
    fun `QR-19 numbers above 999 keep all their digits, an empty prefix is allowed`() {
        val labels = AdvanceLabelsInput(prefix = "", from = 999, to = 1000).toLabels(existing = emptySet()).valid()

        assertEquals(numbers("999", "1000"), labels.numbers)
    }

    @Test
    fun `QR-19 numbers of live hives are skipped, ignoring case`() {
        val labels = AdvanceLabelsInput(prefix = "v-", from = 1, to = 4).toLabels(existing = setOf("V-002", "x-003")).valid()

        assertEquals(numbers("v-001", "v-003", "v-004"), labels.numbers)
        assertEquals(numbers("v-002"), labels.skipped)
    }

    @Test
    fun `QR-19 an empty or reversed range is rejected`() {
        AdvanceLabelsInput(prefix = "V-", from = null, to = 3).toLabels(emptySet()).assertRejectedWithExactly(ValidationError.LABEL_RANGE_INVALID)
        AdvanceLabelsInput(prefix = "V-", from = 5, to = 3).toLabels(emptySet()).assertRejectedWithExactly(ValidationError.LABEL_RANGE_INVALID)
        AdvanceLabelsInput(prefix = "V-", from = -1, to = 3).toLabels(emptySet()).assertRejectedWithExactly(ValidationError.LABEL_RANGE_INVALID)
    }

    @Test
    fun `QR-19 at most 200 labels at once`() {
        AdvanceLabelsInput(prefix = "V-", from = 1, to = 200).toLabels(emptySet()).valid()
        AdvanceLabelsInput(prefix = "V-", from = 1, to = 201).toLabels(emptySet()).assertRejectedWithExactly(ValidationError.LABEL_RANGE_TOO_LARGE)
    }

    @Test
    fun `QR-19 the numbers follow the rules of hive numbers`() {
        AdvanceLabelsInput(prefix = "V|", from = 1, to = 2).toLabels(emptySet()).assertRejectedWithExactly(ValidationError.HIVE_NUMBER_CONTAINS_PIPE)
        AdvanceLabelsInput(prefix = "X".repeat(30), from = 1, to = 2).toLabels(emptySet()).assertRejectedWithExactly(ValidationError.HIVE_NUMBER_TOO_LONG)
    }

    @Test
    fun `QR-41 numbers printed in advance have at most 20 characters`() {
        AdvanceLabelsInput("x".repeat(17), 1, 1).toLabels(emptySet()).let { assertTrue(it is Validated.Valid) }
        assertEquals(Validated.Invalid(setOf(ValidationError.HIVE_NUMBER_TOO_LONG)), AdvanceLabelsInput("x".repeat(18), 1, 1).toLabels(emptySet()))
    }
}
