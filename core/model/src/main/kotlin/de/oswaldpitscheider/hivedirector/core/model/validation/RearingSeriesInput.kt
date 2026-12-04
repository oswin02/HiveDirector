package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** RS-12: the numbers of a series after the larvae grafted. */
data class RearingCountsInput(val accepted: Int? = null, val capped: Int? = null, val hatched: Int? = null, val laying: Int? = null)

/**
 * Raw form values of a [RearingSeries] (RS-01, RS-05, RS-12, RS-27). The cancel date is not part of it; an edit keeps it.
 * The copies of the mating station are added when it is saved. [steps] count only for a new series. Without [counts] an edit keeps the saved ones.
 */
data class RearingSeriesInput(
    val name: String? = null,
    val graftDate: LocalDate,
    val breederQueenId: UUID? = null,
    val breederText: String? = null,
    val starterColonyId: UUID? = null,
    val finisherColonyId: UUID? = null,
    val grafted: Int? = null,
    val notes: String? = null,
    val steps: List<RearingStepPlan> = RearingStep.table(),
    val counts: RearingCountsInput? = null,
    val matingStationId: UUID? = null,
) {
    /** [saved] are the counts of the series as stored, which stay without [counts]. */
    fun toEntity(meta: RecordMeta, saved: RearingCountsInput = RearingCountsInput()): Validated<RearingSeries> = validate {
        val counts = counts ?: saved
        val name = required(normalizeText(name), ValidationError.REARING_NAME_MISSING)
        check((normalizeText(this@RearingSeriesInput.name)?.length ?: 0) <= RearingSeries.NAME_MAX_LENGTH, ValidationError.REARING_NAME_TOO_LONG)
        val breeder = normalizeText(breederText)
        check(breederQueenId == null || breeder == null, ValidationError.REARING_BREEDER_BOTH)
        check((breeder?.length ?: 0) <= RearingSeries.BREEDER_TEXT_MAX_LENGTH, ValidationError.REARING_BREEDER_TOO_LONG)
        check(grafted.isEmptyOrIn(RearingSeries.GRAFTED), ValidationError.REARING_GRAFTED_OUT_OF_RANGE)
        checkCounts(grafted, counts)
        check(steps.all { it.day in RearingSeries.DAYS }, ValidationError.REARING_DAY_OUT_OF_RANGE)
        thenBuild {
            RearingSeries(
                meta = meta, name = name.value, graftDate = graftDate, breederQueenId = breederQueenId, breederText = breeder,
                starterColonyId = starterColonyId, finisherColonyId = finisherColonyId, grafted = grafted,
                accepted = counts.accepted, capped = counts.capped, hatched = counts.hatched, laying = counts.laying,
                steps = RearingStep.table().map { plan -> steps.firstOrNull { it.step == plan.step } ?: plan },
                notes = normalizeText(notes), matingStationId = matingStationId,
            )
        }
    }

    /** RS-12: each count is 0 or more and not larger than the nearest earlier one that is entered. */
    private fun Checks.checkCounts(grafted: Int?, counts: RearingCountsInput) {
        var most = grafted
        listOf(
            counts.accepted to ValidationError.REARING_ACCEPTED_OUT_OF_RANGE,
            counts.capped to ValidationError.REARING_CAPPED_OUT_OF_RANGE,
            counts.hatched to ValidationError.REARING_HATCHED_OUT_OF_RANGE,
            counts.laying to ValidationError.REARING_LAYING_OUT_OF_RANGE,
        ).forEach { (count, error) ->
            if (count == null) return@forEach
            check(count >= 0 && count <= (most ?: Int.MAX_VALUE), error)
            most = count
        }
    }
}
