package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** HQ-03, ADR 0074: a lab analysis of a batch. Each value is in thousandths of its unit ([HoneyValue]). */
data class HarvestAnalysis(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val batchId: UUID,
    val date: LocalDate,
    val lab: String? = null,
    val waterMilli: Int? = null,
    val hmfMilli: Int? = null,
    val diastaseMilli: Int? = null,
    val sugarSumMilli: Int? = null,
    val sucroseMilli: Int? = null,
    val insolubleMilli: Int? = null,
    val freeAcidsMilli: Int? = null,
    val conductivityMilli: Int? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = batchId

    fun valueOf(value: HoneyValue): Int? = when (value) {
        HoneyValue.WATER -> waterMilli
        HoneyValue.HMF -> hmfMilli
        HoneyValue.DIASTASE -> diastaseMilli
        HoneyValue.SUGAR_SUM -> sugarSumMilli
        HoneyValue.SUCROSE -> sucroseMilli
        HoneyValue.INSOLUBLE -> insolubleMilli
        HoneyValue.FREE_ACIDS -> freeAcidsMilli
        HoneyValue.CONDUCTIVITY -> conductivityMilli
    }

    /** The values that were given, in the order of [HoneyValue]. */
    fun values(): Map<HoneyValue, Int> = HoneyValue.entries.mapNotNull { v -> valueOf(v)?.let { v to it } }.toMap()
}
