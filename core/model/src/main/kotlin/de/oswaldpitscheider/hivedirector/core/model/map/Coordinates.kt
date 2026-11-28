package de.oswaldpitscheider.hivedirector.core.model.map

import java.util.Locale

/** AM-02: a latitude or longitude as text, with at most 6 decimal places. */
object Coordinates {
    fun format(value: Double): String = String.format(Locale.ROOT, "%.6f", value).trimEnd('0').trimEnd('.')
}
