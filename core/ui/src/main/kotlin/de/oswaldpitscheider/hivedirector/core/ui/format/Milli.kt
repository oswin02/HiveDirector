package de.oswaldpitscheider.hivedirector.core.ui.format

import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * A quantity in thousandths as the language writes it: up to three decimals, no trailing zeros, no thousands
 * separator, so the text can be edited and parsed again (ST-03).
 */
fun formatMilli(milli: Int, locale: Locale = Locale.getDefault()): String =
    DecimalFormat("0.###", DecimalFormatSymbols.getInstance(locale)).format(BigDecimal.valueOf(milli.toLong(), 3))

/** MO-04: a VAT rate in tenths of a percent as the language writes it, e.g. "10" or "4,5". */
fun formatPercent(permille: Int, locale: Locale = Locale.getDefault()): String =
    DecimalFormat("0.#", DecimalFormatSymbols.getInstance(locale)).format(BigDecimal.valueOf(permille.toLong(), 1))

/** MO-01: an amount in cents as euro, with the currency sign and the separators of the language. */
fun formatEuro(cents: Long, locale: Locale = Locale.getDefault()): String =
    java.text.NumberFormat.getCurrencyInstance(locale).apply { currency = java.util.Currency.getInstance("EUR") }.format(BigDecimal.valueOf(cents, 2))

/** MO-01: an amount in cents as it is typed into a form: two decimals when there are cents ("6,50"), none when it is whole, no currency sign. */
fun formatEuroInput(cents: Int, locale: Locale = Locale.getDefault()): String =
    DecimalFormat(if (cents % 100 == 0) "0" else "0.00", DecimalFormatSymbols.getInstance(locale)).format(BigDecimal.valueOf(cents.toLong(), 2))
