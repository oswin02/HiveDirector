package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** One extraction, identified by the [code] printed on the jars. */
data class HarvestBatch(
    override val meta: RecordMeta,
    val code: String,
    val date: LocalDate,
    val extractorName: String? = null,
    val honeyType: String? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null
}
