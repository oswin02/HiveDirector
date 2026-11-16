package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** ST-01, ADR 0076: material of the operation. Lives in the beekeeping file, so staff see the stock. */
data class StockItem(
    override val meta: RecordMeta,
    val name: String,
    val kind: StockKind,
    val unit: StockUnit,
    /** Minimum stock in thousandths of the unit; null without a minimum. */
    val minimumMilli: Int? = null,
    /** Where it lies, e.g. "Cellar, shelf 2". */
    val place: String? = null,
    val active: Boolean = true,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 60
        const val PLACE_MAX_LENGTH = 60
    }
}

/** ST-05: a change of an item's stock. */
data class StockBooking(
    override val meta: RecordMeta,
    /** Hard reference: the item. */
    val itemId: UUID,
    val date: LocalDate,
    /** Thousandths of the unit; positive in, negative out, never zero. */
    val quantityMilli: Int,
    val reason: StockReason,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = itemId
}

/** ST-02: the fixed kinds of items. */
enum class StockKind(val code: String) {
    JARS("JARS"),
    LIDS("LIDS"),
    LABELS("LABELS"),
    FRAMES("FRAMES"),
    FEED("FEED"),
    TREATMENT("TREATMENT"),
    OTHER("OTHER"),
    ;

    companion object {
        fun fromCode(code: String): StockKind? = entries.firstOrNull { it.code == code }
    }
}

/** ST-02: the fixed units; quantities are whole pieces, or kg and litre with three decimals (ST-03). */
enum class StockUnit(val code: String) {
    PIECE("PIECE"),
    KG("KG"),
    LITRE("LITRE"),
    ;

    companion object {
        fun fromCode(code: String): StockUnit? = entries.firstOrNull { it.code == code }
    }
}

/** ST-05: why the stock changed. */
enum class StockReason(val code: String) {
    PURCHASE("PURCHASE"),
    USE("USE"),
    CORRECTION("CORRECTION"),
    OTHER("OTHER"),
    ;

    companion object {
        fun fromCode(code: String): StockReason? = entries.firstOrNull { it.code == code }
    }
}
