package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.time.LocalDate
import java.util.UUID

/** The queens made from a rearing series (RS-17, RS-18, RS-30, RS-32). */
object RearingQueens {
    /** RS-17: how many queens are made at once. */
    val AT_ONCE = 1..100

    /** RS-17, RS-32: the day after grafting on which the queens hatch. */
    private const val HATCHING_DAY = 12L

    /** RS-17: the live queens that were made from the series. */
    fun made(seriesId: UUID, queens: List<Queen>): Int = queens.count { it.rearingSeriesId == seriesId && !it.meta.isDeleted }

    /** RS-17: the number hatched minus the queens made, at least 0; null when no number hatched is entered. */
    fun left(series: RearingSeries, queens: List<Queen>): Int? = series.hatched?.let { (it - made(series.meta.id, queens)).coerceAtLeast(0) }

    /** RS-17: why [count] queens cannot be made from [series], or null. */
    fun check(series: RearingSeries, count: Int, queens: List<Queen>): ValidationError? {
        val left = left(series, queens)
        return when {
            count !in AT_ONCE -> ValidationError.REARING_QUEENS_COUNT_OUT_OF_RANGE
            left != null && count > left -> ValidationError.REARING_QUEENS_MORE_THAN_HATCHED
            else -> null
        }
    }

    /** RS-17, RS-30: a new queen of [series]; its station gives the mating from the copies the series keeps. */
    fun build(series: RearingSeries, meta: RecordMeta, today: LocalDate, notes: String? = null): Validated<Queen> {
        val atStation = series.matingStationId != null || series.matingStationName != null
        val input = QueenInput(
            year = hatchingDay(series).year,
            origin = QueenOrigin.OWN_REARING,
            motherId = series.breederQueenId,
            motherText = series.breederText,
            father = QueenFather.DRONE_COLONY.takeIf { atStation },
            fatherText = series.droneColony.takeIf { atStation },
            mating = QueenMating.MATING_STATION.takeIf { atStation },
            matingPlace = series.matingStationName,
            notes = notes,
        )
        return when (val checked = input.toEntity(meta, today)) {
            is Validated.Invalid -> checked
            is Validated.Valid -> Validated.Valid(checked.value.copy(rearingSeriesId = series.meta.id))
        }
    }

    /** RS-32: from when the queen of a queen cell heads the new colony: the later of the formation and the hatching, not after today. */
    fun assignedFrom(series: RearingSeries, formationDate: LocalDate, today: LocalDate): LocalDate =
        minOf(maxOf(formationDate, hatchingDay(series)), today)

    private fun hatchingDay(series: RearingSeries): LocalDate = series.graftDate.plusDays(HATCHING_DAY)
}
