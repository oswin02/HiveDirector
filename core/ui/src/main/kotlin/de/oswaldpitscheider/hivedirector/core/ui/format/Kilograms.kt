package de.oswaldpitscheider.hivedirector.core.ui.format

import de.oswaldpitscheider.hivedirector.core.model.Grams
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * An amount in kg as the language writes it, up to three decimals and without trailing zeros, e.g. "12,5"
 * (HV-06). No thousands separator, so the text can be edited and parsed again (HV-04).
 */
fun formatKilograms(amount: Grams, locale: Locale): String {
    val format = DecimalFormat("0.###", DecimalFormatSymbols.getInstance(locale))
    return format.format(BigDecimal.valueOf(amount.value.toLong(), 3))
}
