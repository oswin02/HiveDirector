package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** A treatment of a colony with a withdrawal period taken from the product label. */
data class Treatment(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val colonyId: UUID,
    /** Start of the treatment. */
    val date: LocalDate,
    /** Last day of a treatment over several days. */
    val endDate: LocalDate? = null,
    val product: String,
    val dose: String? = null,
    /** Entered by the user from the product label. The app never suggests a value. */
    val withdrawalDays: Int,
    val notes: String? = null,
    /** Soft reference: who treated (WA-02). */
    val personId: UUID? = null,
    /** Soft reference: the medicine purchase it came from (TR-03). */
    val purchaseId: UUID? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId
}
