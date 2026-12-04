package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/**
 * Raw form values of a [ColonyFormation] (CF-04, CF-06). What a kind does not ask for is dropped, so a form that was filled
 * in for another kind first keeps nothing of it: the mother colony of a purchase, the combs and the source outside their kinds,
 * a queen without the choice QUEEN, a
 * rearing series without a queen cell (RS-32).
 */
data class ColonyFormationInput(
    val kind: FormationKind,
    val date: LocalDate,
    val motherColonyId: UUID? = null,
    val broodFrames: Int? = null,
    val foodFrames: Int? = null,
    val queenGiven: QueenGiven = QueenGiven.NONE,
    val queenId: UUID? = null,
    val source: String? = null,
    val notes: String? = null,
    /** RS-32: the rearing series of the queen cell. */
    val rearingSeriesId: UUID? = null,
) {
    fun toEntity(meta: RecordMeta, colonyId: UUID, today: LocalDate): Validated<ColonyFormation> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        val askedMother = kind != FormationKind.PURCHASED && kind != FormationKind.PACKAGE
        check(!(kind.isSplit || kind == FormationKind.MERGE) || motherColonyId != null, ValidationError.FORMATION_MOTHER_MISSING)
        check(!kind.isSplit || listOf(broodFrames, foodFrames).all { it.isEmptyOrIn(ColonyFormation.FRAMES) }, ValidationError.FORMATION_FRAMES_OUT_OF_RANGE)
        val hasSource = kind == FormationKind.PURCHASED || kind == FormationKind.PACKAGE
        val source = if (hasSource) normalizeText(source) else null
        check((source?.length ?: 0) <= ColonyFormation.SOURCE_MAX_LENGTH, ValidationError.FORMATION_SOURCE_TOO_LONG)
        thenBuild {
            ColonyFormation(
                meta, colonyId, kind, date,
                motherColonyId = motherColonyId.takeIf { askedMother },
                broodFrames = broodFrames.takeIf { kind.isSplit },
                foodFrames = foodFrames.takeIf { kind.isSplit },
                queenGiven = queenGiven,
                queenId = queenId.takeIf { queenGiven == QueenGiven.QUEEN },
                source = source,
                notes = normalizeText(notes),
                rearingSeriesId = rearingSeriesId.takeIf { queenGiven == QueenGiven.CELL },
            )
        }
    }
}
