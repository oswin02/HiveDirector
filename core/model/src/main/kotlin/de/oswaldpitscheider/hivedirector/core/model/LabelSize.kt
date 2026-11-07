package de.oswaldpitscheider.hivedirector.core.model

/** HT-13, ADR 0062: the size of a type's labels in whole millimetres, each side 40–200 (QR-40). */
data class LabelSize(val widthMm: Int, val heightMm: Int)
