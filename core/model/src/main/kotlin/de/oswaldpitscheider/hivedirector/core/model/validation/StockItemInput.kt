package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockUnit

/** Raw form values of a [StockItem] (ST-01 to ST-03); [minimumMilli] is already parsed with [parseStockQuantity]. */
data class StockItemInput(
    val name: String,
    val kind: StockKind?,
    val unit: StockUnit?,
    val minimumMilli: Int? = null,
    val place: String? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, active: Boolean): Validated<StockItem> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@StockItemInput.name)?.length ?: 0) <= StockItem.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        val kind = required(kind, ValidationError.KIND_MISSING)
        val unit = required(unit, ValidationError.UNIT_MISSING)
        check((normalizeText(place)?.length ?: 0) <= StockItem.PLACE_MAX_LENGTH, ValidationError.PLACE_TOO_LONG)
        check(minimumMilli == null || minimumMilli >= 0, ValidationError.AMOUNT_NOT_POSITIVE)
        check(isWholeIfPieces(minimumMilli), ValidationError.QUANTITY_NOT_WHOLE)
        thenBuild {
            StockItem(
                meta = meta,
                name = name.value,
                kind = kind.value,
                unit = unit.value,
                minimumMilli = minimumMilli,
                place = normalizeText(place),
                active = active,
                notes = normalizeText(notes),
            )
        }
    }

    /** A minimum in pieces is a whole number (ST-03). */
    private fun isWholeIfPieces(milli: Int?): Boolean = milli == null || unit != StockUnit.PIECE || milli % 1000 == 0
}
