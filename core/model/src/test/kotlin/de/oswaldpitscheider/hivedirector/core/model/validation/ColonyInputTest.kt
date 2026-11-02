package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.INSPECTION_INTERVAL_OUT_OF_RANGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.QUEEN_YEAR_OUT_OF_RANGE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class ColonyInputTest {

    private val input = ColonyInput(name = "Queen Anne")

    @ParameterizedTest
    @ValueSource(ints = [1, 14, 60])
    fun `HM-22 inspection interval of 1 to 60 days is accepted`(days: Int) {
        assertEquals(days, input.copy(inspectionIntervalDays = days).toEntity(testMeta(), TODAY).valid().inspectionIntervalDays)
    }

    @Test
    fun `HM-22 empty inspection interval is accepted`() {
        assertNull(input.toEntity(testMeta(), TODAY).valid().inspectionIntervalDays)
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 61, -7])
    fun `HM-22 inspection interval outside 1 to 60 days is rejected`(days: Int) {
        input.copy(inspectionIntervalDays = days).toEntity(testMeta(), TODAY)
            .assertRejectedWithExactly(INSPECTION_INTERVAL_OUT_OF_RANGE)
    }

    @ParameterizedTest
    @ValueSource(ints = [2000, 2021, 2026])
    fun `HM-26 queen year from 2000 to the current year is accepted`(year: Int) {
        assertEquals(year, input.copy(queenYear = year).toEntity(testMeta(), TODAY).valid().queenYear)
    }

    @Test
    fun `HM-26 empty queen year is accepted`() {
        assertNull(input.toEntity(testMeta(), TODAY).valid().queenYear)
    }

    @ParameterizedTest
    @ValueSource(ints = [1999, 2027])
    fun `HM-26 queen year outside 2000 to the current year is rejected`(year: Int) {
        input.copy(queenYear = year).toEntity(testMeta(), TODAY).assertRejectedWithExactly(QUEEN_YEAR_OUT_OF_RANGE)
    }

    @Test
    fun `LO-08 HM-20 a colony can be created without a name, a blank name becomes empty`() {
        assertNull((ColonyInput().toEntity(testMeta(), TODAY) as Validated.Valid).value.name)
        assertNull((ColonyInput(name = "  ").toEntity(testMeta(), TODAY) as Validated.Valid).value.name)
    }

    @Test
    fun `text fields are trimmed and blank text becomes null`() {
        val colony = ColonyInput(name = " Queen Anne ", originNotes = " from Hans ", queenNotes = " ", notes = null)
            .toEntity(testMeta(), TODAY).valid()

        assertEquals("Queen Anne", colony.name)
        assertEquals("from Hans", colony.originNotes)
        assertNull(colony.queenNotes)
    }
}
