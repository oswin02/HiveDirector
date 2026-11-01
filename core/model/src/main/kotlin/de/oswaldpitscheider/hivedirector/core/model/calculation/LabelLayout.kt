package de.oswaldpitscheider.hivedirector.core.model.calculation

/**
 * The grid of labels on a plain A4 page, in whole mm (QR-11). Columns and rows follow from the label size,
 * the margin and the gap: as many labels as fit. By default the labels lie edge to edge, so one
 * cut separates two neighbours; the foil margin comes from spreading them on the laminating pouch (QR-17).
 */
data class LabelPage(
    val labelWidthMm: Int,
    val labelHeightMm: Int,
    val marginMm: Int,
    val gapMm: Int,
) {
    /** QR-11: as many labels per row as fit across the page. */
    val columns: Int get() = LabelLayout.fitting(LabelLayout.PAGE_WIDTH_MM, labelWidthMm, this)

    /** QR-11: as many rows as fit down the page. */
    val rows: Int get() = LabelLayout.fitting(LabelLayout.PAGE_HEIGHT_MM, labelHeightMm, this)

    val labelsPerPage: Int get() = columns * rows

    companion object {
        /** 10 + 3 × 60 + 10 = 200 mm wide, 10 + 4 × 65 + 10 = 280 mm high. */
        val DEFAULT = LabelPage(labelWidthMm = 60, labelHeightMm = 65, marginMm = 10, gapMm = 0)
    }
}

/** One label on a page, measured in mm from the top left corner of the page. */
data class LabelRect(val xMm: Int, val yMm: Int, val widthMm: Int, val heightMm: Int)

/** Where the labels go on A4 pages (QR-14, QR-15). Pure, so it is tested on the JVM. */
object LabelLayout {
    const val PAGE_WIDTH_MM = 210
    const val PAGE_HEIGHT_MM = 297

    /** QR-14: at least one label fits on an A4 page. */
    fun fits(page: LabelPage): Boolean = page.columns >= 1 && page.rows >= 1

    /** How many labels of [size] fit next to each other in [pageSize]: n × size + (n − 1) × gap ≤ pageSize − 2 × margin. */
    internal fun fitting(pageSize: Int, size: Int, page: LabelPage): Int {
        val room = pageSize - 2 * page.marginMm
        return if (room < size) 0 else (room + page.gapMm) / (size + page.gapMm)
    }

    /** [count] labels, row by row from the top left; further pages when one is full (QR-15). One list per page. */
    fun place(page: LabelPage, count: Int): List<List<LabelRect>> {
        require(fits(page)) { "The label page does not fit on A4: $page" }
        return (0 until count).map { index -> rect(page, index % page.labelsPerPage) }.chunked(page.labelsPerPage)
    }

    private fun rect(page: LabelPage, slot: Int): LabelRect {
        val column = slot % page.columns
        val row = slot / page.columns
        return LabelRect(
            xMm = page.marginMm + column * (page.labelWidthMm + page.gapMm),
            yMm = page.marginMm + row * (page.labelHeightMm + page.gapMm),
            widthMm = page.labelWidthMm,
            heightMm = page.labelHeightMm,
        )
    }
}
