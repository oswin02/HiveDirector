package de.oswaldpitscheider.hivedirector.core.model.validation

private val DECIMAL = Regex("""-?\d+(?:[.,]\d+)?""")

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
