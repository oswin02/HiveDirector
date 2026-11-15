package de.oswaldpitscheider.hivedirector.core.model.validation

private val DECIMAL = Regex("""-?\d+(?:[.,]\d+)?""")
private val WHOLE_NUMBER = Regex("""\d{1,9}""")
private val MILLI = Regex("""(\d{1,6})(?:[.,](\d+))?""")

/**
 * Parses a decimal form field such as a coordinate. Comma and point are both decimal separators.
 * A blank field is no value; anything else that is not a plain number is rejected.
 */
fun parseDecimal(text: String): Validated<Double?> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return Validated.Valid(null)
    if (!DECIMAL.matches(trimmed)) return Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT))
    return Validated.Valid(trimmed.replace(',', '.').toDouble())
}

/** Parses a whole-number form field such as a year or a number of days. A blank field is no value. */
fun parseWholeNumber(text: String): Validated<Int?> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return Validated.Valid(null)
    if (!WHOLE_NUMBER.matches(trimmed)) return Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT))
    return Validated.Valid(trimmed.toInt())
}

/**
 * HQ-03: parses a value of at least 0 with up to [maxDecimals] decimals into thousandths, comma or point as separator.
 * A blank field is no value.
 */
fun parseMilli(text: String, maxDecimals: Int = 3): Validated<Int?> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return Validated.Valid(null)
    val match = MILLI.matchEntire(trimmed) ?: return Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT))
    val (whole, decimals) = match.destructured
    if (decimals.length > maxDecimals) return Validated.Invalid(setOf(ValidationError.NUMBER_TOO_MANY_DECIMALS))
    return Validated.Valid(whole.toInt() * 1000 + decimals.padEnd(3, '0').toInt())
}
