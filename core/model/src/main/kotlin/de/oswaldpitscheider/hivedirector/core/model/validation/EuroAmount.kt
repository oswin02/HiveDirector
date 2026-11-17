package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Booking

private val EURO = Regex("""(\d+)(?:[.,](\d+))?""")
private val VAT = Regex("""(\d{1,4})(?:[.,](\d+))?""")

/**
 * MO-01: parses an amount in euro into whole cents: digits with an optional comma or point and up to two decimals, no
 * thousands separator. The amount is at least one cent, or zero when [allowZero] is set as for a price (SA-01), and at most
 * 999,999.99 euro.
 */
fun parseEuroCents(text: String, allowZero: Boolean = false): Validated<Int> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return Validated.Invalid(setOf(ValidationError.AMOUNT_MISSING))
    val match = EURO.matchEntire(trimmed) ?: return Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT))
    val (whole, decimals) = match.destructured
    if (decimals.length > 2) return Validated.Invalid(setOf(ValidationError.NUMBER_TOO_MANY_DECIMALS))
    val cents = whole.toBigInteger() * 100.toBigInteger() + decimals.padEnd(2, '0').toBigInteger()
    return when {
        cents.signum() == 0 && !allowZero -> Validated.Invalid(setOf(ValidationError.AMOUNT_NOT_POSITIVE))
        cents > Booking.MAX_AMOUNT_CENTS.toBigInteger() -> Validated.Invalid(setOf(ValidationError.AMOUNT_TOO_LARGE))
        else -> Validated.Valid(cents.toInt())
    }
}

/** MO-04: parses a VAT rate in percent into tenths of a percent, 0 to 100 with one decimal. A blank field is no rate. */
fun parseVatPermille(text: String): Validated<Int?> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return Validated.Valid(null)
    val match = VAT.matchEntire(trimmed) ?: return Validated.Invalid(setOf(ValidationError.NUMBER_INVALID_FORMAT))
    val (whole, decimals) = match.destructured
    if (decimals.length > 1) return Validated.Invalid(setOf(ValidationError.NUMBER_TOO_MANY_DECIMALS))
    val permille = whole.toInt() * 10 + decimals.ifEmpty { "0" }.toInt()
    return if (permille > Booking.MAX_VAT_PERMILLE) Validated.Invalid(setOf(ValidationError.VAT_OUT_OF_RANGE)) else Validated.Valid(permille)
}
