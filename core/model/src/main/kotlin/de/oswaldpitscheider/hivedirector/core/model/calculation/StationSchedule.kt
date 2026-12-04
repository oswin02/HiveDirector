package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** RS-23: an opening time of one day. */
data class OpeningHours(val from: LocalTime, val to: LocalTime)

/** RS-28: what the notes of a station task hold: the opening times of its day, the meeting point and the rules. */
data class StationVisit(val hours: List<OpeningHours>, val meetingPoint: String?, val rules: String?)

/** RS-29: what is wrong with the days at a mating station. */
enum class StationHint { NO_BRINGING_DAY, FETCHING_EARLY, NO_FETCHING_DAY }

/** RS-28: the days of a series at a mating station; null when no opening day is left. */
data class StationDays(val bringing: LocalDate?, val fetching: LocalDate?, val hint: StationHint? = null)

/** RS-28: the opening days of a mating station and the days a series brings and fetches its mating nucs. */
object StationSchedule {
    /** RS-28: the opening times of [date], earliest first: the weekly times inside the season and the single dates. */
    fun hoursOn(station: MatingStation, date: LocalDate): List<OpeningHours> {
        val weekly = station.openings.filter { it.weekday == date.dayOfWeek && inSeason(station, date) }.map { OpeningHours(it.from, it.to) }
        val single = station.openingDates.filter { it.date == date }.map { OpeningHours(it.from, it.to) }
        return (weekly + single).distinct().sortedWith(compareBy({ it.from }, { it.to }))
    }

    /** RS-28: what the notes of a task at [date] hold. */
    fun visit(station: MatingStation, date: LocalDate) = StationVisit(hoursOn(station, date), station.meetingPoint, station.notes)

    /**
     * RS-28: when the mating nucs of a series grafted on [graftDate] are brought to [station] and fetched, with the days of
     * [steps]. Once they are brought, on [broughtOn], fetching counts from that day.
     */
    fun days(station: MatingStation, graftDate: LocalDate, steps: List<RearingStepPlan>, broughtOn: LocalDate? = null): StationDays {
        val calculated = broughtOn ?: RearingSchedule.date(graftDate, steps, RearingStep.TO_STATION)
        val wait = (steps.firstOrNull { it.step == RearingStep.FROM_STATION }?.day ?: RearingStep.FROM_STATION.day).toLong()
        if (!hasOpeningData(station)) return StationDays(calculated, calculated.plusDays(wait))
        val bringing = broughtOn ?: firstOpeningDay(station, calculated) ?: return StationDays(null, null, StationHint.NO_BRINGING_DAY)
        val after = bringing.plusDays(1)
        firstOpeningDay(station, maxOf(bringing.plusDays(wait), after))?.let { return StationDays(bringing, it) }
        val last = lastOpeningDay(station, after, before = bringing.plusDays(wait))
            ?: return StationDays(bringing, null, StationHint.NO_FETCHING_DAY)
        return StationDays(bringing, last, StationHint.FETCHING_EARLY)
    }

    private fun hasOpeningData(station: MatingStation) =
        station.seasonStart != null || station.seasonEnd != null || station.openings.isNotEmpty() || station.openingDates.isNotEmpty()

    /** A missing first or last day leaves the season open on that side. */
    private fun inSeason(station: MatingStation, date: LocalDate) =
        station.seasonStart?.let { date >= it } != false && station.seasonEnd?.let { date <= it } != false

    private fun firstOpeningDay(station: MatingStation, onOrAfter: LocalDate): LocalDate? {
        val from = maxOf(onOrAfter, station.seasonStart ?: onOrAfter)
        val weekly = station.openings.map { from.with(TemporalAdjusters.nextOrSame(it.weekday)) }.filter { inSeason(station, it) }
        val single = station.openingDates.map { it.date }.filter { it >= onOrAfter }
        return (weekly + single).minOrNull()
    }

    /** The last opening day from [from] on and before [before]. */
    private fun lastOpeningDay(station: MatingStation, from: LocalDate, before: LocalDate): LocalDate? {
        if (before <= from) return null
        val latest = minOf(before.minusDays(1), station.seasonEnd ?: before.minusDays(1))
        val weekly = station.openings.map { latest.with(TemporalAdjusters.previousOrSame(it.weekday)) }.filter { inSeason(station, it) }
        val single = station.openingDates.map { it.date }.filter { it < before }
        return (weekly + single).filter { it >= from }.maxOrNull()
    }
}
