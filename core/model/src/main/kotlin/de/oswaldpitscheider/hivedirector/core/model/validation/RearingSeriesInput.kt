package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/**
 * Raw form values of a [RearingSeries] (RS-01, RS-05). The counts after grafting, the mating station and the cancel date
 * are not part of it; an edit keeps them. [steps] count only for a new series.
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
) {
    fun toEntity(meta: RecordMeta): Validated<RearingSeries> = validate {
        val name = required(normalizeText(name), ValidationError.REARING_NAME_MISSING)
        check((normalizeText(this@RearingSeriesInput.name)?.length ?: 0) <= RearingSeries.NAME_MAX_LENGTH, ValidationError.REARING_NAME_TOO_LONG)
        val breeder = normalizeText(breederText)
        check(breederQueenId == null || breeder == null, ValidationError.REARING_BREEDER_BOTH)
        check((breeder?.length ?: 0) <= RearingSeries.BREEDER_TEXT_MAX_LENGTH, ValidationError.REARING_BREEDER_TOO_LONG)
        check(grafted.isEmptyOrIn(RearingSeries.GRAFTED), ValidationError.REARING_GRAFTED_OUT_OF_RANGE)
        check(steps.all { it.day in RearingSeries.DAYS }, ValidationError.REARING_DAY_OUT_OF_RANGE)
        thenBuild {
            RearingSeries(
                meta = meta, name = name.value, graftDate = graftDate, breederQueenId = breederQueenId, breederText = breeder,
                starterColonyId = starterColonyId, finisherColonyId = finisherColonyId, grafted = grafted,
                steps = RearingStep.table().map { plan -> steps.firstOrNull { it.step == plan.step } ?: plan },
                notes = normalizeText(notes),
            )
        }
    }
}
