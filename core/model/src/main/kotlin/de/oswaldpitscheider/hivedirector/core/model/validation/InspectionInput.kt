package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import java.time.LocalDate
import java.util.UUID

/** Raw form values of an [Inspection]. The hive is not entered: the repository determines it from the placements (IN-06). */
data class InspectionInput(
    val colonyId: UUID,
    val date: LocalDate,
    val strength: Int? = null,
    val broodFrames: Int? = null,
    val eggsSeen: Boolean? = null,
    val openBroodSeen: Boolean? = null,
    val cappedBroodSeen: Boolean? = null,
    val queenSeen: Boolean? = null,
    val queenCells: QueenCells? = null,
    val queenlessSuspected: Boolean? = null,
    val foodStores: Int? = null,
    val notes: String? = null,
    val personId: UUID? = null,
    /** BT-01: half points, 2 to 8. */
    val gentleness: Int? = null,
    val calmness: Int? = null,
    val swarmTendency: Int? = null,
    /** IN-14 */
    val combChanges: CombChanges = CombChanges.NONE,
) {
    /** [hiveId] is the hive of the colony's placement on [date] (IN-06). */
    fun toEntity(meta: RecordMeta, today: LocalDate, hiveId: UUID?): Validated<Inspection> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE) // IN-02
        check(strength.isEmptyOrIn(Scale1to5.RANGE), ValidationError.STRENGTH_OUT_OF_RANGE) // IN-03
        check(foodStores.isEmptyOrIn(Scale1to5.RANGE), ValidationError.FOOD_STORES_OUT_OF_RANGE) // IN-03
        check(broodFrames.isEmptyOrIn(BROOD_FRAMES), ValidationError.BROOD_FRAMES_OUT_OF_RANGE) // IN-04
        check(listOf(gentleness, calmness, swarmTendency).all { it.isEmptyOrIn(TraitScore.HALVES) }, ValidationError.TRAIT_OUT_OF_RANGE) // BT-01
        check(combChanges.inRange, ValidationError.COMB_CHANGE_OUT_OF_RANGE) // IN-14
        thenBuild {
            Inspection(
                meta = meta,
                colonyId = colonyId,
                hiveId = hiveId,
                date = date,
                strength = strength?.let(::Scale1to5),
                broodFrames = broodFrames,
                eggsSeen = eggsSeen,
                openBroodSeen = openBroodSeen,
                cappedBroodSeen = cappedBroodSeen,
                queenSeen = queenSeen,
                queenCells = queenCells,
                queenlessSuspected = queenlessSuspected,
                foodStores = foodStores?.let(::Scale1to5),
                notes = normalizeText(notes),
                personId = personId,
                gentleness = gentleness?.let(::TraitScore),
                calmness = calmness?.let(::TraitScore),
                swarmTendency = swarmTendency?.let(::TraitScore),
                combChanges = combChanges,
            )
        }
    }

    companion object {
        /** IN-04. */
        val BROOD_FRAMES = 0..30

        /** A new inspection starts with today's date (IN-02). */
        fun new(colonyId: UUID, today: LocalDate): InspectionInput = InspectionInput(colonyId = colonyId, date = today)
    }
}
