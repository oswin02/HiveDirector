package de.oswaldpitscheider.hivedirector.core.ui.component

import java.text.NumberFormat

/** A value with one decimal place in the format of the app's language, e.g. a degree sum (GD-17). */
fun oneDecimal(value: Double): String =
    NumberFormat.getNumberInstance().apply { minimumFractionDigits = 1; maximumFractionDigits = 1 }.format(value)
