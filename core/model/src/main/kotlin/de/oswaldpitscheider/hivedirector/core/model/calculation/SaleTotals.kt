package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.SaleLine

/** SA-03: the total of a sale, calculated from its lines and never stored. */
object SaleTotals {
    /** Jars times the price per jar; loose honey grams times the price per kilogram, rounded half up to the cent. */
    fun lineCents(line: SaleLine): Int =
        if (line.jars != null) {
            line.jars * line.unitPriceCents
        } else {
            val grams = (line.grams ?: 0).toLong()
            ((grams * line.unitPriceCents * 2 + 1000) / 2000).toInt()
        }

    fun totalCents(lines: List<SaleLine>): Long = lines.filter { !it.meta.isDeleted }.sumOf { lineCents(it).toLong() }

    /** MO-04: net and VAT of a line at its rate; null without a rate. */
    fun lineVat(line: SaleLine): VatAmounts? = line.vatPermille?.let { VatAmounts.of(lineCents(line), it) }
}
