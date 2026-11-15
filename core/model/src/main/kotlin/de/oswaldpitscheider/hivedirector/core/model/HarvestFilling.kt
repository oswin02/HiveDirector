package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** HQ-07, ADR 0074: honey of a batch filled into jars, optionally with the label numbers handed out by the EOS. */
data class HarvestFilling(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val batchId: UUID,
    val date: LocalDate,
    val jars: Int,
    /** Both label numbers or none; from is not above to. */
    val labelFrom: Int? = null,
    val labelTo: Int? = null,
    val jarGrams: Int? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = batchId

    /** How many label numbers the filling uses; null without label numbers. */
    val labelCount: Int? get() = if (labelFrom != null && labelTo != null) labelTo - labelFrom + 1 else null
}
