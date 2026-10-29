package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** An amount of honey in a batch, per colony or for the whole extractor. */
data class HarvestEntry(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val batchId: UUID,
    /** Soft reference: null when recorded for the whole extractor. */
    val colonyId: UUID? = null,
    val amount: Grams,
) : SyncedRecord {
    override val parentId: UUID? get() = batchId
}
