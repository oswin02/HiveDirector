package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.ui.format.formatMilli

/** A quantity of honey: jars, or kilograms for loose honey (grams in the data). */
@Composable
internal fun quantityText(jars: Int?, grams: Int?): String =
    if (jars != null) pluralStringResource(R.plurals.sales_jars_count, jars, jars) else stringResource(R.string.sales_kilograms_value, formatMilli(grams ?: 0))

/** The amount a stock warning names: jars of the size, or the grams of loose honey. */
@Composable
internal fun amountText(amount: Long, loose: Boolean): String =
    if (loose) stringResource(R.string.sales_kilograms_value, formatMilli(amount.toInt())) else pluralStringResource(R.plurals.sales_jars_count, amount.toInt(), amount.toInt())
