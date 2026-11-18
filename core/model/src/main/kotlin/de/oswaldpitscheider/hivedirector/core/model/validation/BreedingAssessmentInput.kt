package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [BreedingAssessment] (BT-06): scores in half points, 2 to 8; bee streets 0 to 30. */
data class BreedingAssessmentInput(
    val colonyId: UUID,
    val year: Int,
    val springDevelopment: Int? = null,
    val earlyFlowStrength: Int? = null,
    val winteringIn: Int? = null,
    val winteringOut: Int? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<BreedingAssessment> = validate {
        check(year in BreedingAssessment.FIRST_YEAR..today.year, ValidationError.ASSESSMENT_YEAR_OUT_OF_RANGE)
        check(listOf(springDevelopment, earlyFlowStrength).all { it.isEmptyOrIn(TraitScore.HALVES) }, ValidationError.TRAIT_OUT_OF_RANGE)
        check(listOf(winteringIn, winteringOut).all { it.isEmptyOrIn(BreedingAssessment.STREETS) }, ValidationError.ASSESSMENT_STREETS_OUT_OF_RANGE)
        thenBuild {
            BreedingAssessment(
                meta, colonyId, year, springDevelopment?.let(::TraitScore), earlyFlowStrength?.let(::TraitScore), winteringIn, winteringOut,
            )
        }
    }
}
