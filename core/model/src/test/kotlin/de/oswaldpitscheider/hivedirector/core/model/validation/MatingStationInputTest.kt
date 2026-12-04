package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.OpeningDate
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.WeeklyOpening
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

// RS-23, RS-24: the input of a mating station.
class MatingStationInputTest {

    private val meta = RecordMeta(UUID(0, 1), 1, Instant.EPOCH, UUID(0, 2), null)
    private val june = LocalDate.of(2027, 6, 1)
    private val eight = LocalTime.of(8, 0)
    private val noon = LocalTime.of(12, 0)

    private fun station(input: MatingStationInput) = (input.toEntity(meta) as Validated.Valid).value

    private fun errors(input: MatingStationInput) = (input.toEntity(meta) as Validated.Invalid).errors

    private val named = MatingStationInput(name = "Station")

    @Test
    fun `RS-23 every field is saved trimmed, openings in the order of the week and dates by date`() {
        val input = MatingStationInput(
            name = " Hochtal ", number = " AT 7 ", droneColony = " B12 ", droneLine = " Troiseck ", seasonStart = june, seasonEnd = june,
            openings = listOf(WeeklyOpeningInput(DayOfWeek.SATURDAY, eight, noon), WeeklyOpeningInput(DayOfWeek.MONDAY, eight, noon)),
            openingDates = listOf(OpeningDateInput(june.plusDays(9), eight, noon), OpeningDateInput(june, eight, noon)),
            meetingPoint = " Bridge ", fee = "8,50", wardenName = " Anna ", wardenPhone = " +39 0471 123456 ", notes = " No drones ",
        )

        assertEquals(
            MatingStation(
                meta, "Hochtal", "AT 7", "B12", "Troiseck", june, june,
                listOf(WeeklyOpening(DayOfWeek.MONDAY, eight, noon), WeeklyOpening(DayOfWeek.SATURDAY, eight, noon)),
                listOf(OpeningDate(june, eight, noon), OpeningDate(june.plusDays(9), eight, noon)),
                "Bridge", 850, "Anna", "+39 0471 123456", "No drones",
            ),
            station(input),
        )
    }

    @Test
    fun `RS-23 only the name is required and a fee may be nothing`() {
        assertEquals(MatingStation(meta, "Station"), station(named))
        assertEquals(0, station(named.copy(fee = "0")).feeCents)
        assertEquals(setOf(ValidationError.STATION_NAME_MISSING), errors(MatingStationInput(name = "  ")))
    }

    @Test
    fun `RS-23 the texts have their lengths`() {
        val longest = MatingStationInput(
            name = "n".repeat(60), number = "1".repeat(10), droneColony = "d".repeat(30), droneLine = "l".repeat(60), meetingPoint = "m".repeat(120),
        )

        station(longest)
        assertEquals(
            setOf(
                ValidationError.STATION_NAME_TOO_LONG, ValidationError.STATION_NUMBER_TOO_LONG, ValidationError.STATION_DRONE_COLONY_TOO_LONG,
                ValidationError.STATION_DRONE_LINE_TOO_LONG, ValidationError.STATION_MEETING_POINT_TOO_LONG,
            ),
            errors(
                MatingStationInput(
                    name = "n".repeat(61), number = "1".repeat(11), droneColony = "d".repeat(31), droneLine = "l".repeat(61), meetingPoint = "m".repeat(121),
                ),
            ),
        )
    }

    @Test
    fun `RS-23 up to 4 weekly times and 20 single dates, a fee of 0 or more and a phone number that is one`() {
        val week = WeeklyOpeningInput(DayOfWeek.MONDAY, eight, noon)
        val date = OpeningDateInput(june, eight, noon)

        station(named.copy(openings = List(4) { week }, openingDates = List(20) { date }))
        assertEquals(
            setOf(ValidationError.STATION_TOO_MANY_OPENINGS, ValidationError.STATION_TOO_MANY_DATES),
            errors(named.copy(openings = List(5) { week }, openingDates = List(21) { date })),
        )
        assertEquals(setOf(ValidationError.STATION_FEE_INVALID), errors(named.copy(fee = "-1")))
        assertEquals(setOf(ValidationError.PHONE_INVALID), errors(named.copy(wardenPhone = "call me")))
    }

    @Test
    fun `RS-24 the last day of the season is not before the first`() {
        station(named.copy(seasonStart = june))
        station(named.copy(seasonEnd = june))
        assertEquals(setOf(ValidationError.STATION_SEASON_END_BEFORE_START), errors(named.copy(seasonStart = june, seasonEnd = june.minusDays(1))))
    }

    @Test
    fun `RS-24 each opening time is complete and ends after it begins, and the error says which kind`() {
        assertEquals(ValidationError.STATION_OPENING_END_NOT_AFTER, WeeklyOpeningInput(DayOfWeek.MONDAY, noon, noon).error())
        assertEquals(ValidationError.STATION_OPENING_INCOMPLETE, WeeklyOpeningInput(DayOfWeek.MONDAY, noon, null).error())
        assertEquals(ValidationError.STATION_OPENING_DATE_END_NOT_AFTER, OpeningDateInput(june, noon, eight).error())
        assertEquals(ValidationError.STATION_OPENING_DATE_INCOMPLETE, OpeningDateInput(null, eight, noon).error())
        assertEquals(
            setOf(ValidationError.STATION_OPENING_END_NOT_AFTER, ValidationError.STATION_OPENING_DATE_END_NOT_AFTER),
            errors(named.copy(openings = listOf(WeeklyOpeningInput(DayOfWeek.MONDAY, noon, eight)), openingDates = listOf(OpeningDateInput(june, noon, noon)))),
        )
    }
}
