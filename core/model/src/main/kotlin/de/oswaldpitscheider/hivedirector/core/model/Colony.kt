package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** A bee colony. It can move between hives through [ColonyPlacement]s. */
data class Colony(
    override val meta: RecordMeta,
    /** Optional (LO-08); without it the colony is shown by its hive's number ([calculation.ColonyNames]). */
    val name: String?,
    val origin: ColonyOrigin? = null,
    val originNotes: String? = null,
    /** Year the queen hatched. Determines the marking colour. */
    val queenYear: Int? = null,
    val queenMarked: Boolean? = null,
    val queenNotes: String? = null,
    val status: ColonyStatus = ColonyStatus.ACTIVE,
    /** Overrides the season default when set. */
    val inspectionIntervalDays: Int? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null
}
