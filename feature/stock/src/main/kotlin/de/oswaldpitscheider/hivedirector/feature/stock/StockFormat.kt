package de.oswaldpitscheider.hivedirector.feature.stock

import de.oswaldpitscheider.hivedirector.core.ui.format.formatMilli
import java.util.Locale

/** ST-03: a quantity as the language writes it, see [formatMilli]. */
fun formatStockQuantity(milli: Int, locale: Locale = Locale.getDefault()): String = formatMilli(milli, locale)
