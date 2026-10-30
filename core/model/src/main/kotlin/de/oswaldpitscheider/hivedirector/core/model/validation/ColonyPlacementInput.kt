package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate
import java.util.UUID

/** Values of a [ColonyPlacement]. Rules across placements (HM-30–32) belong to the repository. */
data class ColonyPlacementInput(
    val colonyId: UUID,
    val hiveId: UUID,
    val from: LocalDate,
    val to: LocalDate? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<ColonyPlacement> = validate {
        check(!from.isAfter(today), ValidationError.DATE_IN_FUTURE) // HM-36
        check(to == null || !to.isBefore(from), ValidationError.END_BEFORE_START) // HM-36
        thenBuild { ColonyPlacement(meta = meta, colonyId = colonyId, hiveId = hiveId, from = from, to = to) }
    }
}
