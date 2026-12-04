package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// RS-01, RS-05: the form values of a rearing series.
class RearingSeriesInputTest {

    private val day = LocalDate.of(2027, 5, 20)

    private fun input(name: String? = "2027-1") = RearingSeriesInput(name = name, graftDate = day)

    private fun RearingSeriesInput.check() = toEntity(testMeta())

    @Test
    fun `RS-01 name and day of grafting are enough, the day may be in the future`() {
        val series = RearingSeriesInput(name = " 2027-1 ", graftDate = LocalDate.of(2099, 1, 1), breederText = " ", notes = " ").check().valid()

        assertEquals("2027-1", series.name)
        assertEquals(LocalDate.of(2099, 1, 1), series.graftDate)
        assertNull(series.breederText)
        assertNull(series.notes)
        assertNull(series.grafted)
        assertEquals(RearingStep.table(), series.steps)
    }

    @Test
    fun `RS-01 the name has 1 to 40 characters after trimming`() {
        input("  ").check().assertRejectedWithExactly(ValidationError.REARING_NAME_MISSING)
        input("x".repeat(41)).check().assertRejectedWithExactly(ValidationError.REARING_NAME_TOO_LONG)
        input(" " + "x".repeat(40) + " ").check().valid()
    }

    @Test
    fun `RS-01 the breeder queen is an own queen or a text of up to 60 characters, not both`() {
        input().copy(breederQueenId = UUID(0, 5)).check().valid()
        input().copy(breederText = "x".repeat(60)).check().valid()
        input().copy(breederText = "x".repeat(61)).check().assertRejectedWithExactly(ValidationError.REARING_BREEDER_TOO_LONG)
        input().copy(breederQueenId = UUID(0, 5), breederText = "Huber").check().assertRejectedWithExactly(ValidationError.REARING_BREEDER_BOTH)
    }

    @Test
    fun `RS-01 the larvae grafted are 1 to 500 and the finisher may be the starter`() {
        input().copy(grafted = 1).check().valid()
        input().copy(grafted = 500).check().valid()
        input().copy(grafted = 0).check().assertRejectedWithExactly(ValidationError.REARING_GRAFTED_OUT_OF_RANGE)
        input().copy(grafted = 501).check().assertRejectedWithExactly(ValidationError.REARING_GRAFTED_OUT_OF_RANGE)
        input().copy(starterColonyId = UUID(0, 7), finisherColonyId = UUID(0, 7)).check().valid()
    }

    @Test
    fun `RS-05 the day of a step is -60 to +60, and every step is kept in the order of the table`() {
        input().copy(steps = listOf(RearingStepPlan(RearingStep.GRAFT, -60, true), RearingStepPlan(RearingStep.LAYING, 60, true))).check().valid()
        input().copy(steps = listOf(RearingStepPlan(RearingStep.GRAFT, 61, true))).check().assertRejectedWithExactly(ValidationError.REARING_DAY_OUT_OF_RANGE)
        input().copy(steps = listOf(RearingStepPlan(RearingStep.GRAFT, -61, false))).check().assertRejectedWithExactly(ValidationError.REARING_DAY_OUT_OF_RANGE)

        val steps = input().copy(steps = listOf(RearingStepPlan(RearingStep.LAYING, 30, false))).check().valid().steps

        assertEquals(RearingStep.entries.toList(), steps.map { it.step })
        assertEquals(RearingStepPlan(RearingStep.LAYING, 30, false), steps.last())
    }

    private fun counted(grafted: Int?, accepted: Int? = null, capped: Int? = null, hatched: Int? = null, laying: Int? = null) =
        input().copy(grafted = grafted, counts = RearingCountsInput(accepted, capped, hatched, laying)).check()

    @Test
    fun `RS-12 each count is optional and 0 or more`() {
        val series = counted(20, 0, null, 0).valid()

        assertEquals(0, series.accepted)
        assertNull(series.capped)
        assertEquals(0, series.hatched)
        assertNull(series.laying)
        counted(null, 700, 700, 700, 700).valid()
        counted(null, -1).assertRejectedWithExactly(ValidationError.REARING_ACCEPTED_OUT_OF_RANGE)
    }

    @Test
    fun `RS-12 a count is not larger than the nearest earlier one that is entered`() {
        counted(20, 20, 20, 20, 20).valid()
        counted(20, 21).assertRejectedWithExactly(ValidationError.REARING_ACCEPTED_OUT_OF_RANGE)
        counted(20, 15, 16).assertRejectedWithExactly(ValidationError.REARING_CAPPED_OUT_OF_RANGE)
        counted(20, 15, null, 16).assertRejectedWithExactly(ValidationError.REARING_HATCHED_OUT_OF_RANGE)
        counted(20, null, null, null, 21).assertRejectedWithExactly(ValidationError.REARING_LAYING_OUT_OF_RANGE)
        counted(null, 10, 8, 8, 9).assertRejectedWithExactly(ValidationError.REARING_LAYING_OUT_OF_RANGE)
    }

    @Test
    fun `RS-12 without counts in the input the saved ones are kept and still checked`() {
        val saved = RearingCountsInput(accepted = 15, laying = 4)

        assertEquals(15, input().copy(grafted = 20).toEntity(testMeta(), saved).valid().accepted)
        input().copy(grafted = 10).toEntity(testMeta(), saved).assertRejectedWithExactly(ValidationError.REARING_ACCEPTED_OUT_OF_RANGE)
    }

    @Test
    fun `RS-27 the mating station chosen is part of the input`() {
        val station = java.util.UUID(0, 77)
        val input = RearingSeriesInput(name = "2027-1", graftDate = java.time.LocalDate.of(2027, 5, 20), matingStationId = station)

        val series = (input.toEntity(de.oswaldpitscheider.hivedirector.core.model.RecordMeta(java.util.UUID(0, 1), 1, java.time.Instant.EPOCH, java.util.UUID(0, 2), null)) as Validated.Valid).value

        assertEquals(station, series.matingStationId)
    }
}
