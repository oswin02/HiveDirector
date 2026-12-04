package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// RS-14: the mating nucs of a series.
class RearingNucInputTest {

    private val today = LocalDate.of(2027, 6, 1)
    private val series = UUID(0, 1)
    private val hive = UUID(0, 2)

    private fun one(input: RearingNucInput, others: List<RearingCell> = emptyList(), previous: RearingCell? = null) =
        input.toEntity(testMeta(), series, today, others, previous)

    private fun several(input: RearingNucsInput, others: List<RearingCell> = emptyList()) = input.toEntities({ testMeta() }, series, today, others)

    private fun errors(result: Validated<*>) = (result as Validated.Invalid).errors

    @Test
    fun `RS-14 a nuc is a hive or a free number, with an optional day and an outcome, open at first`() {
        val inHive = (one(RearingNucInput(hiveId = hive)) as Validated.Valid).value
        val numbered = (one(RearingNucInput(label = "  K 7 ", givenDate = today, outcome = RearingOutcome.LAYING)) as Validated.Valid).value

        assertEquals(listOf(hive, null, null, RearingOutcome.OPEN), listOf(inHive.hiveId, inHive.label, inHive.givenDate, inHive.outcome))
        assertEquals(listOf(null, "K 7", today, RearingOutcome.LAYING), listOf(numbered.hiveId, numbered.label, numbered.givenDate, numbered.outcome))
        assertEquals(series, numbered.seriesId)
    }

    @Test
    fun `RS-14 neither or both of hive and number, a long number and a day in the future are rejected`() {
        assertEquals(setOf(ValidationError.REARING_NUC_MISSING), errors(one(RearingNucInput(label = "  "))))
        assertEquals(setOf(ValidationError.REARING_NUC_HIVE_AND_NUMBER), errors(one(RearingNucInput(hiveId = hive, label = "7"))))
        assertEquals(setOf(ValidationError.REARING_NUC_NUMBER_TOO_LONG), errors(one(RearingNucInput(label = "x".repeat(21)))))
        assertEquals(setOf(ValidationError.DATE_IN_FUTURE), errors(one(RearingNucInput(label = "7", givenDate = today.plusDays(1)))))
    }

    @Test
    fun `RS-14 a hive or a number is used once per series`() {
        val others = listOf(RearingCell(testMeta(), series, hiveId = hive), RearingCell(testMeta(), series, label = "K 7"))

        assertEquals(setOf(ValidationError.REARING_NUC_HIVE_USED), errors(one(RearingNucInput(hiveId = hive), others)))
        assertEquals(setOf(ValidationError.REARING_NUC_NUMBER_USED), errors(one(RearingNucInput(label = "k 7"), others)))
    }

    @Test
    fun `RS-14 a nuc keeps its own number, also when a second one arrived through sync`() {
        val twin = RearingCell(testMeta(), series, label = "K 7")
        val own = RearingCell(testMeta(), series, label = "K 7")

        val result = one(RearingNucInput(label = "K 7", outcome = RearingOutcome.FAILED), listOf(twin, own), previous = own)

        assertEquals(RearingOutcome.FAILED, (result as Validated.Valid).value.outcome)
    }

    @Test
    fun `RS-14 several nucs are added at once with the same day`() {
        val labels = RearingNucsInput.labelsOf(" 1, 2;3\n\n K 4 ,")
        val made = (several(RearingNucsInput(hiveIds = listOf(hive), labels = labels, givenDate = today)) as Validated.Valid).value

        assertEquals(listOf("1", "2", "3", "K 4"), labels)
        assertEquals(listOf(hive to null, null to "1", null to "2", null to "3", null to "K 4"), made.map { it.hiveId to it.label })
        assertEquals(setOf<LocalDate?>(today), made.map { it.givenDate }.toSet())
        assertEquals(setOf(RearingOutcome.OPEN), made.map { it.outcome }.toSet())
    }

    @Test
    fun `RS-14 several nucs need at least one, and no number twice`() {
        assertEquals(setOf(ValidationError.REARING_NUC_MISSING), errors(several(RearingNucsInput())))
        assertEquals(setOf(ValidationError.REARING_NUC_NUMBER_USED), errors(several(RearingNucsInput(labels = listOf("a", "A")))))
        assertEquals(setOf(ValidationError.REARING_NUC_HIVE_USED), errors(several(RearingNucsInput(hiveIds = listOf(hive, hive)))))
    }
}
