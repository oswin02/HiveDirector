package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.StockUnit

/**
 * ST-03: parses a quantity as typed into thousandths of the unit. Pieces are whole numbers, kg and litre have up to
 * three decimals; comma and point both separate decimals. An empty field and anything that is no number are refused,
 * and zero too unless [allowZero] is set, as for a counted stock (ST-05).
 */
fun parseStockQuantity(text: String, unit: StockUnit, allowZero: Boolean = false): Validated<Int> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return Validated.Invalid(setOf(ValidationError.AMOUNT_MISSING))
    val milli = when (val parsed = parseMilli(trimmed)) {
        is Validated.Invalid -> return parsed
        is Validated.Valid -> parsed.value ?: return Validated.Invalid(setOf(ValidationError.AMOUNT_MISSING))
    }
    return when {
        unit == StockUnit.PIECE && milli % 1000 != 0 -> Validated.Invalid(setOf(ValidationError.QUANTITY_NOT_WHOLE))
        milli == 0 && !allowZero -> Validated.Invalid(setOf(ValidationError.QUANTITY_ZERO))
        else -> Validated.Valid(milli)
    }
}

/** ST-03: the minimum stock of an item; empty is no minimum and zero is allowed. A null [unit] is read as a plain amount. */
fun parseStockMinimum(text: String, unit: StockUnit?): Validated<Int?> {
    if (text.isBlank()) return Validated.Valid(null)
    return when (val parsed = parseMilli(text)) {
        is Validated.Invalid -> parsed
        is Validated.Valid -> {
            val milli = parsed.value
            if (milli != null && unit == StockUnit.PIECE && milli % 1000 != 0) Validated.Invalid(setOf(ValidationError.QUANTITY_NOT_WHOLE)) else Validated.Valid(milli)
        }
    }
}
