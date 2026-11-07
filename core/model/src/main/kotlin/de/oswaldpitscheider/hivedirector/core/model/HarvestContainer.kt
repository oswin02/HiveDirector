package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** HV-26, ADR 0057: a container the beekeeper fills with a batch, empties and fills again. */
data class HarvestContainer(
    override val meta: RecordMeta,
    /** 1–20 characters; unique among the live containers, ignoring case. */
    val name: String,
    /** HV-29: the container type, a soft reference. */
    val typeId: UUID? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 20
    }
}
