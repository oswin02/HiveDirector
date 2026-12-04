package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.OpeningDate
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.WeeklyOpening
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** A weekly opening time as typed (RS-23). */
data class WeeklyOpeningInput(val weekday: DayOfWeek = DayOfWeek.SATURDAY, val from: LocalTime? = null, val to: LocalTime? = null) {
    /** RS-24: what is wrong with this time, or null. */
    fun error(): ValidationError? = when {
        from == null || to == null -> ValidationError.STATION_OPENING_INCOMPLETE
        to <= from -> ValidationError.STATION_OPENING_END_NOT_AFTER
        else -> null
    }
}

/** A single opening date as typed (RS-23). */
data class OpeningDateInput(val date: LocalDate? = null, val from: LocalTime? = null, val to: LocalTime? = null) {
    /** RS-24: what is wrong with this date, or null. */
    fun error(): ValidationError? = when {
        date == null || from == null || to == null -> ValidationError.STATION_OPENING_DATE_INCOMPLETE
        to <= from -> ValidationError.STATION_OPENING_DATE_END_NOT_AFTER
        else -> null
    }
}

/** Raw form values of a [MatingStation] (RS-23). */
data class MatingStationInput(
    val name: String = "",
    val number: String = "",
    val droneColony: String = "",
    val droneLine: String = "",
    val seasonStart: LocalDate? = null,
    val seasonEnd: LocalDate? = null,
    val openings: List<WeeklyOpeningInput> = emptyList(),
    val openingDates: List<OpeningDateInput> = emptyList(),
    val meetingPoint: String = "",
    val fee: String = "",
    val wardenName: String = "",
    val wardenPhone: String = "",
    val notes: String = "",
) {
    fun toEntity(meta: RecordMeta): Validated<MatingStation> = validate {
        val name = required(normalizeText(name), ValidationError.STATION_NAME_MISSING)
        checkLength(this@MatingStationInput.name, MatingStation.NAME_MAX_LENGTH, ValidationError.STATION_NAME_TOO_LONG)
        checkLength(number, MatingStation.NUMBER_MAX_LENGTH, ValidationError.STATION_NUMBER_TOO_LONG)
        checkLength(droneColony, MatingStation.DRONE_COLONY_MAX_LENGTH, ValidationError.STATION_DRONE_COLONY_TOO_LONG)
        checkLength(droneLine, MatingStation.DRONE_LINE_MAX_LENGTH, ValidationError.STATION_DRONE_LINE_TOO_LONG)
        checkLength(meetingPoint, MatingStation.MEETING_POINT_MAX_LENGTH, ValidationError.STATION_MEETING_POINT_TOO_LONG)
        val feeCents = normalizeText(fee)?.let { parseEuroCents(it, allowZero = true) }
        check(feeCents !is Validated.Invalid, ValidationError.STATION_FEE_INVALID)
        val phone = normalizeText(wardenPhone)
        check(phone?.let(Contact::isValidPhone) != false, ValidationError.PHONE_INVALID)
        check(seasonStart == null || seasonEnd == null || seasonEnd >= seasonStart, ValidationError.STATION_SEASON_END_BEFORE_START)
        check(openings.size <= MatingStation.MAX_OPENINGS, ValidationError.STATION_TOO_MANY_OPENINGS)
        check(openingDates.size <= MatingStation.MAX_OPENING_DATES, ValidationError.STATION_TOO_MANY_DATES)
        (openings.mapNotNull { it.error() } + openingDates.mapNotNull { it.error() }).forEach { check(false, it) }
        thenBuild {
            MatingStation(
                meta = meta, name = name.value, number = normalizeText(number), droneColony = normalizeText(droneColony),
                droneLine = normalizeText(droneLine), seasonStart = seasonStart, seasonEnd = seasonEnd,
                openings = openings.map { WeeklyOpening(it.weekday, it.from!!, it.to!!) }.sortedWith(compareBy({ it.weekday }, { it.from })),
                openingDates = openingDates.map { OpeningDate(it.date!!, it.from!!, it.to!!) }.sortedWith(compareBy({ it.date }, { it.from })),
                meetingPoint = normalizeText(meetingPoint), feeCents = (feeCents as Validated.Valid?)?.value,
                wardenName = normalizeText(wardenName), wardenPhone = phone, notes = normalizeText(notes),
            )
        }
    }

    private fun Checks.checkLength(text: String, most: Int, error: ValidationError) = check((normalizeText(text)?.length ?: 0) <= most, error)
}
