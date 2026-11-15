package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** HV-22, ADR 0057: one run of extracting combs, a part of a batch. */
data class HarvestExtraction(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val batchId: UUID,
    val date: LocalDate,
    /** WA-02, HV-25: who extracted. */
    val personId: UUID?,
    /** What the beekeeper entered, preset with the estimate of the removals. */
    val amount: Grams,
    /** HQ-17: the water content read from the refractometer, in % × 1000. */
    val waterMilli: Int? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = batchId
}
