package de.oswaldpitscheider.hivedirector.core.model.calculation

/** A box for one text, in mm from the label's top left corner. */
data class TextBox(val xMm: Float, val topMm: Float, val widthMm: Float, val heightMm: Float)

/** QR-28: the darker band at the bottom and the room of its text between the lower notches. */
data class AppBand(val topMm: Float, val text: TextBox)

/** Where the QR code and the texts of one label go (QR-28, QR-32), in mm from the label's top left corner. */
data class LabelLines(
    val qrLeftMm: Float,
    val qrTopMm: Float,
    val qrSideMm: Float,
    /** The white field around the QR code reaches this far beyond it. */
    val fieldMm: Float,
    /** The hive number, or the only text of a label without a name. */
    val number: TextBox,
    /** The name between the number and the QR code. */
    val name: TextBox?,
    /** The type below the QR code. */
    val type: TextBox?,
    val appBand: AppBand?,
) {
    companion object {
        /** Room to the label's edge for the lines of name and type. */
        const val SIDE_MM = 3f

        /** The white field around the QR code. */
        const val FIELD_MM = 1.5f

        private const val GAP_MM = 0.8f

        /** The least room for the name: enough for its minimum size (QR-32). */
        private const val NAME_MIN_MM = 3f

        /** QR-32: the QR code's share of the label height; it depends on the label only, never on the lines. */
        private const val QR_SHARE = 0.45f

        /**
         * QR-28, QR-32: the number between the upper notches, the name below it, the QR code centred on the label (as
         * high as the lines above allow on a low label), the type and the band with the app line between the lower
         * notches, as far as they are wanted and fit. Without a name the number stands in the middle of the room above
         * the QR code. Lines that do not fit are left out from the bottom up: the app line first, then the type; the
         * number and the name stay.
         */
        fun place(widthMm: Int, heightMm: Int, name: Boolean, type: Boolean, appLine: Boolean): LabelLines {
            val w = widthMm.toFloat()
            val h = heightMm.toFloat()
            val notch = LabelShape.NOTCH_DIAMETER_MM
            val lineHeight = (h / 13f).coerceIn(3f, 5f)
            val between = TextBox(notch + 0.4f, 0.6f, w - 2 * notch - 0.8f, notch - 1.2f)
            val qrSide = minOf(w - 2 * SIDE_MM - 2 * FIELD_MM, h * QR_SHARE)
            val linesAbove = notch + GAP_MM + if (name) NAME_MIN_MM + GAP_MM else 0f
            val fieldTop = maxOf((h - qrSide) / 2 - FIELD_MM, linesAbove)
            val qrTop = fieldTop + FIELD_MM
            val number = if (name) between else between.copy(topMm = (fieldTop - between.heightMm) / 2)
            val nameBox = if (!name) null else {
                // The room between the number and the QR field, the line in its middle.
                val room = fieldTop - GAP_MM - notch
                val height = minOf(room, lineHeight)
                TextBox(SIDE_MM, notch + (room - height) / 2, w - 2 * SIDE_MM, height)
            }
            val below = qrTop + qrSide + FIELD_MM + GAP_MM
            val bandTop = h - notch
            val app = appLine && below + (if (type) lineHeight else 0f) <= bandTop
            val typeBox = when {
                !type -> null
                below + lineHeight <= bandTop -> TextBox(SIDE_MM, below, w - 2 * SIDE_MM, lineHeight)
                // Next to the lower notches the line has the room between them.
                below + lineHeight <= h - 0.6f -> TextBox(notch + 0.4f, below, w - 2 * notch - 0.8f, lineHeight)
                else -> null
            }
            val band = if (app) AppBand(bandTop, between.copy(topMm = bandTop + 0.6f)) else null
            return LabelLines((w - qrSide) / 2, qrTop, qrSide, FIELD_MM, number, nameBox, typeBox, band)
        }
    }
}
