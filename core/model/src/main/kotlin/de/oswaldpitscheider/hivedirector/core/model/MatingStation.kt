package de.oswaldpitscheider.hivedirector.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

/** RS-23: a weekly opening time of a mating station; [to] is after [from] (RS-24). */
data class WeeklyOpening(val weekday: DayOfWeek, val from: LocalTime, val to: LocalTime)

/** RS-23: a single opening date of a mating station, which counts also outside the season (RS-28). */
data class OpeningDate(val date: LocalDate, val from: LocalTime, val to: LocalTime)

/**
 * RS-23: a mating station as typed by the beekeeper (ADR 0113), changed for each season in the same record (RS-26).
 * The warden's name and phone number are personal data of a third person (AC-15).
 */
data class MatingStation(
    override val meta: RecordMeta,
    val name: String,
    val number: String? = null,
    /** The stud-book number of the drone colony. */
    val droneColony: String? = null,
    val droneLine: String? = null,
    val seasonStart: LocalDate? = null,
    /** Not before [seasonStart] (RS-24). */
    val seasonEnd: LocalDate? = null,
    /** Up to [MAX_OPENINGS]. */
    val openings: List<WeeklyOpening> = emptyList(),
    /** Up to [MAX_OPENING_DATES]. */
    val openingDates: List<OpeningDate> = emptyList(),
    val meetingPoint: String? = null,
    /** Per mating nuc, 0 or more (RS-31). */
    val feeCents: Int? = null,
    val wardenName: String? = null,
    val wardenPhone: String? = null,
    /** Rules and notes. */
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 60
        const val NUMBER_MAX_LENGTH = 10
        const val DRONE_COLONY_MAX_LENGTH = 30
        const val DRONE_LINE_MAX_LENGTH = 60
        const val MEETING_POINT_MAX_LENGTH = 120
        const val MAX_OPENINGS = 4
        const val MAX_OPENING_DATES = 20
    }
}
