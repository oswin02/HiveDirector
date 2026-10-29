package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** A colony living in a hive from [from] until [to]; open while [to] is null. */
data class ColonyPlacement(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val colonyId: UUID,
    /** Soft reference: kept when the hive is deleted. */
    val hiveId: UUID,
    val from: LocalDate,
    val to: LocalDate? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId
}
