package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Raw form values of a [CombChange]. The hive is not entered: the repository determines it from the placements (CB-03). */
data class CombChangeInput(
    val colonyId: UUID,
    val date: LocalDate,
    val changes: CombChanges = CombChanges.NONE,
    val droneBroodCut: Boolean = false,
    val personId: UUID? = null,
    val notes: String? = null,
) {
    /** [hiveId] is the hive of the colony's placement on [date] (CB-03). */
    fun toEntity(meta: RecordMeta, today: LocalDate, hiveId: UUID?): Validated<CombChange> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        check(changes.inRange, ValidationError.COMB_CHANGE_OUT_OF_RANGE)
        check(!changes.isEmpty || droneBroodCut, ValidationError.COMB_CHANGE_EMPTY)
        thenBuild { CombChange(meta, colonyId, hiveId, date, changes, droneBroodCut, personId, normalizeText(notes)) }
    }

    companion object {
        /** CB-02: a new record starts today with every row at 0. */
        fun new(colonyId: UUID, today: LocalDate) = CombChangeInput(colonyId = colonyId, date = today)

        /** CB-04: the days from the record to the task to cut drone brood. */
        val REMIND_DAYS = 1..60

        /** CB-04 */
        const val DEFAULT_REMIND_DAYS = 7
    }
}
