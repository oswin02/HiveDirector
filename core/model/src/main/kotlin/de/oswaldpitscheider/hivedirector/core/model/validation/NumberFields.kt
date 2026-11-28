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
 * HQ-03: parses a value with up to [maxDecimals] decimals into thousandths, comma or point as separator.
 * A blank field is no value. The value is at least 0, unless [signed] allows a leading minus sign (SA-10).
 */
fun parseMilli(text: String, maxDecimals: Int = 3, signed: Boolean = false): Validated<Int?> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return Validated.Valid(null)
    val negative = signed && trimmed.startsWith('-')
    val match = MILLI.matchEntire(if (negative) trimmed.drop(1) else trimmed) ?: return Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT))
    val (whole, decimals) = match.destructured
    if (decimals.length > maxDecimals) return Validated.Invalid(setOf(ValidationError.NUMBER_TOO_MANY_DECIMALS))
    val milli = whole.toInt() * 1000 + decimals.padEnd(3, '0').toInt()
    return Validated.Valid(if (negative) -milli else milli)
}
