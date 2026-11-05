package de.oswaldpitscheider.hivedirector.core.model.calculation

/** One text line of a label, in mm from the label's top edge. */
data class TextLine(val topMm: Float, val heightMm: Float)

/** Where the QR code and the text lines of one label go (QR-28, QR-32), in mm from the label's top left corner. */
data class LabelLines(
    val qrSideMm: Float,
    val qrTopMm: Float,
    val name: TextLine,
    val number: TextLine?,
    val type: TextLine?,
    val appLine: TextLine?,
) {
    companion object {
        const val PADDING_MM = 2f

        /** QR-32: the QR code's share of the label height; it depends on the label only, never on the lines. */
        private const val QR_SHARE = 0.65f

        /**
         * QR-28, QR-32: the QR code at the top, the display name below it, then the number, the type and the line with
         * the app icon as far as they are wanted and fit. Lines that do not fit are left out from the bottom up: the
         * line with the app icon first, then the type, then the number. The name always stays.
         */
        fun place(widthMm: Int, heightMm: Int, number: Boolean, type: Boolean, appLine: Boolean): LabelLines {
            val qrSide = minOf(widthMm - 2 * PADDING_MM, heightMm * QR_SHARE)
            val nameHeight = (heightMm / 9f).coerceIn(3.5f, 7f)
            val smallHeight = (nameHeight / 2).coerceAtLeast(2.5f)
            val name = TextLine(PADDING_MM + qrSide, nameHeight)
            var top = name.topMm + nameHeight
            val bottom = heightMm - PADDING_MM
            fun take(wanted: Boolean, height: Float): TextLine? {
                if (!wanted || top + height > bottom) return null
                return TextLine(top, height).also { top += height }
            }
            val numberLine = take(number, smallHeight)
            val typeLine = take(type, smallHeight)
            // The line with the app icon sits at the bottom edge, with a little room for its band.
            val appLineHeight = smallHeight + 0.5f
            val app = if (appLine && top + appLineHeight <= bottom) TextLine(bottom - appLineHeight, appLineHeight) else null
            return LabelLines(qrSide, PADDING_MM, name, numberLine, typeLine, app)
        }
    }
}
