package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** MO-01, ADR 0075: an income or expense, gross, in euro cents. Lives in the business file (ADR 0076). */
data class Booking(
    override val meta: RecordMeta,
    val type: BookingType,
    val date: LocalDate,
    /** Matches [type] (MO-02). */
    val category: BookingCategory,
    /** Soft reference to an own subcategory of the same category (MO-03). */
    val subcategoryId: UUID? = null,
    val amountCents: Int,
    /** MO-04: the VAT rate in tenths of a percent, 0–1000; null without a rate. */
    val vatPermille: Int? = null,
    val description: String? = null,
    /** MO-08: the stock booking a material, feed or treatment expense created. */
    val stockBookingId: UUID? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val MAX_AMOUNT_CENTS = 99_999_999
        const val DESCRIPTION_MAX_LENGTH = 60
        const val MAX_VAT_PERMILLE = 1000
        const val MAX_RECEIPTS = 5
    }
}

/** MO-03: an own subcategory below a fixed category. */
data class BookingSubcategory(
    override val meta: RecordMeta,
    val category: BookingCategory,
    val name: String,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 40
    }
}

enum class BookingType(val code: String) {
    INCOME("INCOME"),
    EXPENSE("EXPENSE"),
    ;

    companion object {
        fun fromCode(code: String): BookingType? = entries.firstOrNull { it.code == code }
    }
}

/** MO-02: the fixed categories, the same for every operation. */
enum class BookingCategory(val code: String, val type: BookingType) {
    HONEY_SALES("HONEY_SALES", BookingType.INCOME),
    COLONIES_QUEENS("COLONIES_QUEENS", BookingType.INCOME),
    WAX("WAX", BookingType.INCOME),
    SUBSIDIES("SUBSIDIES", BookingType.INCOME),
    OTHER_INCOME("OTHER_INCOME", BookingType.INCOME),
    MATERIAL("MATERIAL", BookingType.EXPENSE),
    FEED("FEED", BookingType.EXPENSE),
    TREATMENT("TREATMENT", BookingType.EXPENSE),
    VEHICLE("VEHICLE", BookingType.EXPENSE),
    FEES("FEES", BookingType.EXPENSE),
    OTHER_EXPENSE("OTHER_EXPENSE", BookingType.EXPENSE),
    ;

    companion object {
        fun fromCode(code: String): BookingCategory? = entries.firstOrNull { it.code == code }
    }
}
