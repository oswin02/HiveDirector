package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** A bee colony. It can move between hives through [ColonyPlacement]s; its queen is a [Queen] of her own (QN-10). */
data class Colony(
    override val meta: RecordMeta,
    /** Optional (LO-08); without it the colony is shown by its hive's number ([calculation.ColonyNames]). */
    val name: String?,
    val origin: ColonyOrigin? = null,
    val originNotes: String? = null,
    val status: ColonyStatus = ColonyStatus.ACTIVE,
    /** Overrides the season default when set. */
    val inspectionIntervalDays: Int? = null,
    val notes: String? = null,
    /** BT-12: why the colony is excluded from breeding; null when it is not. */
    val breedingExclusion: BreedingExclusion? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null
}
