package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** HQ-09, ADR 0074: honey of a batch that was warmed to make it liquid again. */
data class HarvestLiquefaction(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val batchId: UUID,
    val date: LocalDate,
    /** The temperature measured in the honey, in °C. */
    val honeyCelsius: Int,
    /** Type of the melting device. */
    val device: String? = null,
    val deviceCelsius: Int? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = batchId
}
