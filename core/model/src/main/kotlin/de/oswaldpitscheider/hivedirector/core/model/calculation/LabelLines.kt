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
    /** QR-28: the type along the left edge, read from the bottom to the top. */
    val type: TextBox?,
    val appBand: AppBand?,
) {
    companion object {
        /** Room to the label's edge for the lines of the name and the number. */
        const val SIDE_MM = 3f

        /** The white field around the QR code. */
        const val FIELD_MM = 1.0f

        /** QR-28: the type strip along the left edge, its distance from the edge and its width. */
        private const val STRIP_X_MM = 0.8f
        private const val STRIP_WIDTH_MM = 3.2f

        /** QR-28, QR-32: the least height of the band for the app line at its minimum size. */
        private const val BAND_MIN_MM = 6.5f

        /** QR-28: the least height the strip needs for the type at its minimum size. */
        private const val STRIP_MIN_HEIGHT_MM = 12f

        private const val GAP_MM = 0.8f

        /** The least room for the name: enough for its minimum size (QR-32). */
        private const val NAME_MIN_MM = 3f

        /** The least room for the number on a small label: enough for its minimum size (QR-32). */
        private const val NUMBER_MIN_MM = 3.4f

        /** The room between the top edge and the number, and between the number and the name. */
        private const val EDGE_MM = 0.6f
        private const val LINE_GAP_MM = 0.4f

        /** QR-32: the QR code's share of the label height at most; the room between the lines limits it further. */
        private const val QR_SHARE = 0.52f

        /**
         * QR-28, QR-32: the number between the upper notches, the name below it, the QR code centred on the label, the
         * band with the app line between the lower notches, and the type as a strip along the left edge, as far as they
         * are wanted and fit. On a small label the number gets smaller, so that number and name fit above the centred
         * QR code; only where even that is too little does the QR code sit below them. The QR code's size depends on
         * the label only. Without a name the number stands in the middle of the room above the QR code. Lines that do
         * not fit are left out: the app line first, then the type; the number and the name stay.
         */
        fun place(widthMm: Int, heightMm: Int, name: Boolean, type: Boolean, appLine: Boolean): LabelLines {
            val w = widthMm.toFloat()
            val h = heightMm.toFloat()
            val notch = LabelShape.NOTCH_DIAMETER_MM
            val lineHeight = (h / 13f).coerceIn(3f, 5f)
            val between = TextBox(notch + 0.4f, 0.6f, w - 2 * notch - 0.8f, notch - 1.2f)
            // The room above the QR code, with the name's line; it counts whether or not the name is shown.
            val linesAbove = notch + GAP_MM + NAME_MIN_MM + GAP_MM
            val sideRoom = w - 2 * (STRIP_X_MM + STRIP_WIDTH_MM + 0.5f + FIELD_MM)
            // The code stays clear of the lines above and of the bottom edge; on the default label it is centred.
            val qrSide = minOf(sideRoom, h * QR_SHARE, h - linesAbove - 2 * FIELD_MM).coerceAtLeast(0f)
            val block = qrSide + 2 * FIELD_MM
            fun below(top: Float) = top + block + GAP_MM
            // QR-28: centred on the label, with the number smaller where the full rows do not fit above it.
            val labelTop = (h - qrSide) / 2 - FIELD_MM
            val smallRows = if (name) NUMBER_MIN_MM + LINE_GAP_MM + NAME_MIN_MM else NUMBER_MIN_MM
            val centred = labelTop >= linesAbove - 0.01f || labelTop - GAP_MM - EDGE_MM >= smallRows - 0.01f
            val fieldTop = if (centred) labelTop else linesAbove
            val bandHeight = minOf(notch, h - below(fieldTop))
            val qrTop = fieldTop + FIELD_MM
            val fullRows = fieldTop >= linesAbove - 0.01f
            val number: TextBox
            val nameBox: TextBox?
            when {
                !name -> {
                    val height = minOf(between.heightMm, fieldTop - 2 * EDGE_MM)
                    number = between.copy(topMm = (fieldTop - height) / 2, heightMm = height)
                    nameBox = null
                }
                fullRows -> {
                    number = between
                    // The room between the number and the QR field, the line in its middle.
                    val room = fieldTop - GAP_MM - notch
                    val height = minOf(room, lineHeight)
                    nameBox = TextBox(SIDE_MM, notch + (room - height) / 2, w - 2 * SIDE_MM, height)
                }
                else -> {
                    // Number and name share the room above the QR field; the name keeps its least height.
                    val room = fieldTop - GAP_MM - EDGE_MM
                    val height = minOf(between.heightMm, room - NAME_MIN_MM - LINE_GAP_MM)
                    number = between.copy(heightMm = height)
                    val nameTop = EDGE_MM + height + LINE_GAP_MM
                    // Beside the upper notches the name has the room between them.
                    nameBox = if (nameTop < notch) TextBox(between.xMm, nameTop, between.widthMm, fieldTop - GAP_MM - nameTop)
                    else TextBox(SIDE_MM, nameTop, w - 2 * SIDE_MM, fieldTop - GAP_MM - nameTop)
                }
            }
            // QR-28: the band is the notch's height, or shorter where the QR code leaves less room below it.
            val app = appLine && bandHeight >= BAND_MIN_MM
            // QR-28: the strip runs between the notches; a label too low for it has none.
            val stripHeight = h - 2 * notch
            val typeBox = if (type && stripHeight >= STRIP_MIN_HEIGHT_MM) TextBox(STRIP_X_MM, notch, STRIP_WIDTH_MM, stripHeight) else null
            val bandTop = h - bandHeight
            val band = if (app) AppBand(bandTop, TextBox(notch + 0.4f, bandTop + 0.6f, w - 2 * notch - 0.8f, bandHeight - 1.2f)) else null
            return LabelLines((w - qrSide) / 2, qrTop, qrSide, FIELD_MM, number, nameBox, typeBox, band)
        }
    }
}
