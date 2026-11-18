package de.oswaldpitscheider.hivedirector.core.ui.format

import java.util.Locale

/** BT-01: "1", "1.5" … "4" for [halves] half points, in the number format of the language. */
fun scoreText(halves: Int, locale: Locale = Locale.getDefault()): String =
    if (halves % 2 == 0) (halves / 2).toString() else String.format(locale, "%.1f", halves / 2.0)
