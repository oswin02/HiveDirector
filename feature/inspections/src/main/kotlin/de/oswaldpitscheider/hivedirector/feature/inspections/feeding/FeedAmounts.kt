package de.oswaldpitscheider.hivedirector.feature.inspections.feeding

import java.text.NumberFormat
import java.util.Locale

/** FD-04: an amount of feed, kept in thousandths of its unit, as text. */
internal object FeedAmounts {
    /** FD-09: at most two decimals, with the separator of [locale], no grouping. */
    fun number(milli: Int, locale: Locale): String =
        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
            isGroupingUsed = false
        }.format(milli / 1000.0)

    /** FD-04: the text of the form field; empty without an amount. */
    fun edit(milli: Int?, locale: Locale): String = milli?.let { number(it, locale) }.orEmpty()
}
