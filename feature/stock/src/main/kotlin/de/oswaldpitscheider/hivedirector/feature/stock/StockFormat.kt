package de.oswaldpitscheider.hivedirector.feature.stock

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * A quantity in thousandths as the language writes it: up to three decimals, no trailing zeros, no thousands separator,
 * so the text can be edited and parsed again (ST-03).
 */
fun formatStockQuantity(milli: Int, locale: Locale = Locale.getDefault()): String =
    DecimalFormat("0.###", DecimalFormatSymbols.getInstance(locale)).format(java.math.BigDecimal.valueOf(milli.toLong(), 3))
