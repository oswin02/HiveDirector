package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.QUEEN_FATHER_TWICE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.QUEEN_MOTHER_CYCLE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.QUEEN_MOTHER_TWICE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.QUEEN_NUMBER_TOO_LONG
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.QUEEN_TEXT_TOO_LONG
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.QUEEN_YEAR_OR_NUMBER_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.QUEEN_YEAR_OUT_OF_RANGE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDate
import java.util.UUID

// QN-01, QN-03, QN-05 to QN-07: the fields of a queen; HM-26: her year.
class QueenInputTest {

    private val today = LocalDate.of(2026, 11, 18)

    @Test
    fun `QN-01 a queen is saved with only a year or only a number, the other fields optional and trimmed`() {
        val byYear = QueenInput(year = 2025).toEntity(testMeta(), today).valid()
        val byNumber = QueenInput(studbookNumber = " BZ 12-2025 ", line = "  ", notes = " Calm ").toEntity(testMeta(), today).valid()

        assertEquals(2025, byYear.year)
        assertNull(byYear.studbookNumber)
        assertEquals(QueenStatus.ACTIVE, byYear.status)
        assertEquals("BZ 12-2025", byNumber.studbookNumber)
        assertNull(byNumber.line)
        assertEquals("Calm", byNumber.notes)
    }

    @Test
    fun `QN-01 without a year and without a number the queen is rejected`() {
        QueenInput(studbookNumber = "  ", marked = true, notes = "Carnica").toEntity(testMeta(), today).assertRejectedWithExactly(QUEEN_YEAR_OR_NUMBER_MISSING)
    }

    @Test
    fun `QN-01 all fields are kept`() {
        val mother = UUID.randomUUID()
        val queen = QueenInput(
            studbookNumber = "7", year = 2024, marked = true, clipped = false, breed = QueenBreed.CARNICA, line = "Troiseck",
            origin = QueenOrigin.OWN_REARING, motherId = mother, father = QueenFather.DRONE_COLONY, fatherText = "Kaltenbrunn",
            mating = QueenMating.MATING_STATION, matingPlace = "Kaltenbrunn", matingDate = LocalDate.of(2024, 6, 20),
        ).toEntity(testMeta(), today).valid()

        assertEquals(true, queen.marked)
        assertEquals(false, queen.clipped)
        assertEquals(QueenBreed.CARNICA, queen.breed)
        assertEquals("Troiseck", queen.line)
        assertEquals(QueenOrigin.OWN_REARING, queen.origin)
        assertEquals(mother, queen.motherId)
        assertEquals(QueenFather.DRONE_COLONY, queen.father)
        assertEquals("Kaltenbrunn", queen.fatherText)
        assertEquals(QueenMating.MATING_STATION, queen.mating)
        assertEquals("Kaltenbrunn", queen.matingPlace)
        assertEquals(LocalDate.of(2024, 6, 20), queen.matingDate)
    }

    @ParameterizedTest
    @ValueSource(ints = [2000, 2013, 2026])
    fun `HM-26 QN-01 the year from 2000 to the current year is accepted`(year: Int) {
        assertEquals(year, QueenInput(year = year).toEntity(testMeta(), today).valid().year)
    }

    @ParameterizedTest
    @ValueSource(ints = [1999, 2027, 0])
    fun `HM-26 QN-01 a year outside 2000 to the current year is rejected`(year: Int) {
        QueenInput(year = year).toEntity(testMeta(), today).assertRejectedWithExactly(QUEEN_YEAR_OUT_OF_RANGE)
    }

    @Test
    fun `QN-01 the number has at most 30 characters, line and other texts at most 60`() {
        QueenInput(studbookNumber = "1".repeat(30)).toEntity(testMeta(), today).valid()
        QueenInput(studbookNumber = "1".repeat(31)).toEntity(testMeta(), today).assertRejectedWithExactly(QUEEN_NUMBER_TOO_LONG)
        QueenInput(year = 2025, line = "l".repeat(60)).toEntity(testMeta(), today).valid()
        listOf(
            QueenInput(year = 2025, line = "l".repeat(61)),
            QueenInput(year = 2025, motherText = "m".repeat(61)),
            QueenInput(year = 2025, father = QueenFather.QUEEN, fatherText = "f".repeat(61)),
            QueenInput(year = 2025, mating = QueenMating.MATING_STATION, matingPlace = "p".repeat(61)),
        ).forEach { it.toEntity(testMeta(), today).assertRejectedWithExactly(QUEEN_TEXT_TOO_LONG) }
    }

    @ParameterizedTest
    @EnumSource(QueenStatus::class)
    fun `QN-03 every status can be set, with its date, which is not in the future`(status: QueenStatus) {
        val queen = QueenInput(year = 2023, status = status, statusDate = today).toEntity(testMeta(), today).valid()

        assertEquals(status, queen.status)
        assertEquals(today, queen.statusDate)
        QueenInput(year = 2023, status = status, statusDate = today.plusDays(1)).toEntity(testMeta(), today).assertRejectedWithExactly(DATE_IN_FUTURE)
    }

    @Test
    fun `QN-05 the mother is an own queen or a text, not both, and not the queen herself`() {
        val meta = testMeta()
        QueenInput(year = 2025, motherText = "Breeder Huber 2023").toEntity(testMeta(), today).valid()
        QueenInput(year = 2025, motherId = UUID.randomUUID(), motherText = "Huber").toEntity(testMeta(), today).assertRejectedWithExactly(QUEEN_MOTHER_TWICE)
        QueenInput(year = 2025, motherId = meta.id).toEntity(meta, today).assertRejectedWithExactly(QUEEN_MOTHER_CYCLE)
    }

    @Test
    fun `QN-06 the father is a kind with an own queen or a text, not both, the queen only with a known father`() {
        val father = UUID.randomUUID()
        assertEquals(father, QueenInput(year = 2025, father = QueenFather.QUEEN, fatherQueenId = father).toEntity(testMeta(), today).valid().fatherQueenId)
        assertEquals(QueenFather.UNKNOWN, QueenInput(year = 2025, father = QueenFather.UNKNOWN).toEntity(testMeta(), today).valid().father)
        QueenInput(year = 2025, father = QueenFather.QUEEN, fatherQueenId = father, fatherText = "x").toEntity(testMeta(), today)
            .assertRejectedWithExactly(QUEEN_FATHER_TWICE)
        assertNull(QueenInput(year = 2025, father = QueenFather.UNKNOWN, fatherQueenId = father).toEntity(testMeta(), today).valid().fatherQueenId)
        assertNull(QueenInput(year = 2025, fatherQueenId = father).toEntity(testMeta(), today).valid().fatherQueenId)
    }

    @Test
    fun `QN-07 the mating has the station only at a mating station and a date only with a kind, not in the future`() {
        val atStand = QueenInput(year = 2025, mating = QueenMating.OWN_STAND, matingPlace = "Linde", matingDate = LocalDate.of(2025, 6, 1))
            .toEntity(testMeta(), today).valid()
        val none = QueenInput(year = 2025, matingDate = LocalDate.of(2025, 6, 1)).toEntity(testMeta(), today).valid()

        assertNull(atStand.matingPlace)
        assertEquals(LocalDate.of(2025, 6, 1), atStand.matingDate)
        assertNull(none.matingDate)
        QueenInput(year = 2025, mating = QueenMating.INSEMINATION, matingDate = today.plusDays(1)).toEntity(testMeta(), today)
            .assertRejectedWithExactly(DATE_IN_FUTURE)
    }
}
