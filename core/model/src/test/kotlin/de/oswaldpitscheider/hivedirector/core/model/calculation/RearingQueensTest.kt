package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// RS-17, RS-30, RS-32: the queens made from a rearing series.
class RearingQueensTest {
    private val today = LocalDate.of(2027, 7, 1)
    private fun meta(deletedAt: Instant? = null) = RecordMeta(UUID.randomUUID(), 1, Instant.EPOCH, UUID(0, 1), deletedAt)
    private val mother = UUID.randomUUID()
    private val series = RearingSeries(meta(), "2027-1", LocalDate.of(2027, 6, 1), breederQueenId = mother)

    private fun built(of: RearingSeries, notes: String? = null) = (RearingQueens.build(of, meta(), today, notes) as Validated.Valid).value

    private fun made(deletedAt: Instant? = null) = Queen(meta(deletedAt), year = 2027, rearingSeriesId = series.meta.id)

    @Test
    fun `RS-17 a queen has the breeder as mother, the year of day 12, own rearing, active and the series`() {
        val queen = built(series)

        assertEquals(mother, queen.motherId)
        assertNull(queen.motherText)
        assertEquals(2027, queen.year)
        assertEquals(QueenOrigin.OWN_REARING, queen.origin)
        assertEquals(QueenStatus.ACTIVE, queen.status)
        assertEquals(series.meta.id, queen.rearingSeriesId)
        assertNull(queen.mating)
        assertNull(queen.father)
        assertNull(queen.notes)
    }

    @Test
    fun `RS-17 the year is that of day 12 after grafting and a breeder from outside is the mother as text`() {
        val newYear = series.copy(graftDate = LocalDate.of(2026, 12, 25), breederQueenId = null, breederText = "Hofer 12")

        val queen = built(newYear)

        assertEquals(2027, queen.year)
        assertNull(queen.motherId)
        assertEquals("Hofer 12", queen.motherText)
    }

    @Test
    fun `RS-17 1 to 100 queens, at most those hatched minus those made, deleted ones not counted`() {
        val hatched = series.copy(hatched = 5)
        val queens = listOf(made(), made(), made(deletedAt = Instant.EPOCH), Queen(meta(), year = 2027))

        assertEquals(3, RearingQueens.left(hatched, queens))
        assertNull(RearingQueens.check(hatched, 3, queens))
        assertEquals(ValidationError.REARING_QUEENS_MORE_THAN_HATCHED, RearingQueens.check(hatched, 4, queens))
        assertEquals(ValidationError.REARING_QUEENS_COUNT_OUT_OF_RANGE, RearingQueens.check(series, 0, queens))
        assertEquals(ValidationError.REARING_QUEENS_COUNT_OUT_OF_RANGE, RearingQueens.check(series, 101, queens))
        assertNull(RearingQueens.left(series, queens))
        assertNull(RearingQueens.check(series, 100, queens))
        assertEquals(0, RearingQueens.left(series.copy(hatched = 1), queens))
    }

    @Test
    fun `RS-30 a series with a station gives the mating, the copied station name and drone colony`() {
        val atStation = series.copy(matingStationId = UUID.randomUUID(), matingStationName = "Hochtal", droneColony = "B12")

        val queen = built(atStation, "Nuc K-1")

        assertEquals(QueenMating.MATING_STATION, queen.mating)
        assertEquals("Hochtal", queen.matingPlace)
        assertEquals(QueenFather.DRONE_COLONY, queen.father)
        assertEquals("B12", queen.fatherText)
        assertNull(queen.matingDate)
        assertEquals("Nuc K-1", queen.notes)
    }

    @Test
    fun `RS-32 the queen of a colony is assigned from the later of formation and day 12, not after today`() {
        val day12 = LocalDate.of(2027, 6, 13)

        assertEquals(day12, RearingQueens.assignedFrom(series, LocalDate.of(2027, 6, 11), today))
        assertEquals(LocalDate.of(2027, 6, 20), RearingQueens.assignedFrom(series, LocalDate.of(2027, 6, 20), today))
        assertEquals(LocalDate.of(2027, 6, 12), RearingQueens.assignedFrom(series, LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 12)))
    }
}
