package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Grams

private const val MAX_DECIMALS = 3
private val AMOUNT = Regex("""(\d+)(?:[.,](\d+))?""")

/**
 * Parses an amount in kg into whole grams (HV-04): digits with an optional comma or point
 * and up to three decimals. The amount must be greater than 0.
 */
fun parseKilograms(text: String): Validated<Grams> {
    val match = AMOUNT.matchEntire(text.trim()) ?: return Validated.Invalid(setOf(ValidationError.AMOUNT_INVALID_FORMAT))
    val (wholeKg, decimals) = match.destructured
    if (decimals.length > MAX_DECIMALS) return Validated.Invalid(setOf(ValidationError.AMOUNT_TOO_MANY_DECIMALS))

    val grams = wholeKg.toBigInteger() * 1000.toBigInteger() + decimals.padEnd(MAX_DECIMALS, '0').toBigInteger()
    return when {
        grams.signum() == 0 -> Validated.Invalid(setOf(ValidationError.AMOUNT_NOT_POSITIVE))
        grams > Int.MAX_VALUE.toBigInteger() -> Validated.Invalid(setOf(ValidationError.AMOUNT_TOO_LARGE))
        else -> Validated.Valid(Grams(grams.toInt()))
    }
}
