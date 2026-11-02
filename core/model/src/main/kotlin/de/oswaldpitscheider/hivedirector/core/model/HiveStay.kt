package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** A hive standing at an apiary from [from] until [to]; open while [to] is null (WA-11, ADR 0037). */
data class HiveStay(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val hiveId: UUID,
    /** Soft reference: kept when the apiary is deleted. */
    val apiaryId: UUID,
    val from: LocalDate,
    val to: LocalDate? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = hiveId
}
