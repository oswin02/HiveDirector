package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** TR-01: a purchase of a medicine for the treatment register. Treatments may name it (TR-03). */
data class MedicinePurchase(
    override val meta: RecordMeta,
    /** As written on the package. */
    val product: String,
    val activeIngredient: String? = null,
    val batchNumber: String? = null,
    /** Not in the future. */
    val purchasedOn: LocalDate,
    val supplier: String? = null,
    /** Free text, e.g. "2 × 10 strips". */
    val quantity: String? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null
}
