package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** SA-01: honey as it is sold, in jars of one size or loose by the kilogram. Lives in the business file. */
data class Product(
    override val meta: RecordMeta,
    val name: String,
    val honeyType: String? = null,
    /** Null for a loose product sold by the kilogram. */
    val jarGrams: Int? = null,
    /** Per jar, or per kilogram for a loose product. */
    val consumerPriceCents: Int,
    /** Null: the consumer price applies to everyone (SA-01). */
    val retailerPriceCents: Int? = null,
    val active: Boolean = true,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 60
    }
}

/** SA-02: a buyer of honey; optional on a sale. Lives in the business file. */
data class Customer(
    override val meta: RecordMeta,
    val name: String,
    val retailer: Boolean = false,
    val phone: String? = null,
    val address: String? = null,
    val notes: String? = null,
    val active: Boolean = true,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 60
        const val ADDRESS_MAX_LENGTH = 200
    }
}

/** SA-03: a sale with its lines; the total is calculated. */
data class Sale(
    override val meta: RecordMeta,
    val date: LocalDate,
    /** Soft reference; null for a sale without customer. */
    val customerId: UUID? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null
}

/** SA-03: jars of one size, or loose honey, of one batch. */
data class SaleLine(
    override val meta: RecordMeta,
    /** Hard reference: the sale. */
    val saleId: UUID,
    /** Soft reference. */
    val productId: UUID,
    /** Soft reference to the harvest batch (SA-05). */
    val batchId: UUID,
    /** Copied from the product when saved; null for loose honey, which is counted in [grams]. */
    val jarGrams: Int? = null,
    val jars: Int? = null,
    val grams: Int? = null,
    /** Per jar, or per kilogram for loose honey. */
    val unitPriceCents: Int,
    val vatPermille: Int? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = saleId
}

/** SA-10: honey that left the stock without a sale, or an inventory. */
data class HoneyCorrection(
    override val meta: RecordMeta,
    /** Soft reference to the harvest batch. */
    val batchId: UUID,
    val date: LocalDate,
    /** Jars of a size, both or none; exactly one of [jars] and [grams] is set. */
    val jarGrams: Int? = null,
    val jars: Int? = null,
    val grams: Int? = null,
    val reason: HoneyCorrectionReason,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null
}

enum class HoneyCorrectionReason(val code: String) {
    BREAKAGE("BREAKAGE"),
    OWN_USE("OWN_USE"),
    GIFT("GIFT"),
    LOSS("LOSS"),
    INVENTORY("INVENTORY"),
    ;

    companion object {
        fun fromCode(code: String): HoneyCorrectionReason? = entries.firstOrNull { it.code == code }
    }
}
