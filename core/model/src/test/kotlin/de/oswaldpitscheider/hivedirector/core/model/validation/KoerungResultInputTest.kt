package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// KO-01, KO-02: what a Körung result needs.
class KoerungResultInputTest {
    private val today = LocalDate.parse("2026-11-19")
    private val meta = RecordMeta.create(UUID.randomUUID(), Instant.parse("2026-11-19T10:00:00Z"), UUID.randomUUID())
    private val queenId = UUID.randomUUID()

    private fun input(
        date: String = "2026-09-10",
        wingsQueen: Int? = null,
        workers: Int? = 50,
        drones: Int? = null,
        cubital: Int? = null,
        hantel: Int? = null,
        discoidal: Int? = null,
        counts: Map<KoerungCount, Int> = emptyMap(),
    ) = KoerungResultInput(queenId, LocalDate.parse(date), KoerungKind.FULL, wingsQueen, workers, drones, cubital, hantel, discoidal, counts)

    private fun errors(input: KoerungResultInput) = (input.toEntity(meta, today) as? Validated.Invalid)?.errors.orEmpty()

    @Test
    fun `KO-01 a result with a date and a kind is valid, every sample and mean is optional`() {
        val result = (KoerungResultInput(queenId, today, KoerungKind.PARTIAL_1, null, null, null, null, null, null, emptyMap()).toEntity(meta, today) as Validated.Valid).value

        assertEquals(queenId, result.queenId)
        assertEquals(KoerungKind.PARTIAL_1, result.kind)
    }

    @Test
    fun `KO-01 the date is not in the future`() {
        assertEquals(setOf(ValidationError.DATE_IN_FUTURE), errors(input(date = "2026-11-20")))
    }

    @Test
    fun `KO-01 a sample has one individual or more`() {
        assertEquals(setOf(ValidationError.KOERUNG_SAMPLE_INVALID), errors(input(workers = 0)))
        assertEquals(setOf(ValidationError.KOERUNG_SAMPLE_INVALID), errors(input(wingsQueen = -1)))
        assertTrue(errors(input(wingsQueen = 1, drones = 25)).isEmpty())
    }

    @Test
    fun `KO-02 the cubital and hantel index are 0 or more and the discoidal shift is between minus 1 and plus 1`() {
        assertTrue(errors(input(cubital = 235, hantel = 410, discoidal = -35)).isEmpty())
        assertEquals(setOf(ValidationError.KOERUNG_MEAN_OUT_OF_RANGE), errors(input(cubital = -1)))
        assertEquals(setOf(ValidationError.KOERUNG_MEAN_OUT_OF_RANGE), errors(input(hantel = -5)))
        assertEquals(setOf(ValidationError.KOERUNG_MEAN_OUT_OF_RANGE), errors(input(discoidal = 101)))
        assertEquals(setOf(ValidationError.KOERUNG_MEAN_OUT_OF_RANGE), errors(input(discoidal = -101)))
    }

    @Test
    fun `KO-02 a count is 0 or more`() {
        assertEquals(setOf(ValidationError.KOERUNG_COUNT_NEGATIVE), errors(input(counts = mapOf(KoerungCount.HAIR_SHORT to -1))))
    }

    @Test
    fun `KO-02 the counts of a trait cannot exceed the individuals of its sample`() {
        val fifty = mapOf(KoerungCount.HAIR_SHORT to 35, KoerungCount.HAIR_MEDIUM to 15)

        assertTrue(errors(input(workers = 50, counts = fifty)).isEmpty())
        assertEquals(setOf(ValidationError.KOERUNG_COUNTS_EXCEED_SAMPLE), errors(input(workers = 49, counts = fifty)))
        // The drones are another sample.
        assertEquals(setOf(ValidationError.KOERUNG_COUNTS_EXCEED_SAMPLE), errors(input(drones = 5, counts = mapOf(KoerungCount.DRONE_MARK_E to 6))))
        // Without a given sample size nothing is compared.
        assertTrue(errors(input(workers = null, counts = fifty)).isEmpty())
    }
}
