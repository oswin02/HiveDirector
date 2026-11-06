package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Grams

/** HV-20: the weight of a full honey comb typed in kg, up to two decimals; null when [text] is empty. Read inside `thenBuild`. */
internal fun Checks.optionalCombWeight(text: String?): Checked<Grams>? {
    val typed = text?.trim().orEmpty()
    if (typed.isEmpty()) return null
    val parsed = parseKilograms(typed)
    if (parsed is Validated.Valid) check(parsed.value.value % GRAMS_PER_HUNDREDTH == 0, ValidationError.WEIGHT_TOO_MANY_DECIMALS)
    return accept(parsed)
}

private const val GRAMS_PER_HUNDREDTH = 10
