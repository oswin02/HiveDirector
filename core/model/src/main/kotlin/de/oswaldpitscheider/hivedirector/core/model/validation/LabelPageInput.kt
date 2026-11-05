package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelLayout
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage

/** The label page as entered in the settings; empty values are null (QR-11). */
data class LabelPageInput(
    val labelWidthMm: Int?,
    val labelHeightMm: Int?,
    val marginMm: Int?,
    val gapMm: Int?,
) {
    fun toLabelPage(): Validated<LabelPage> {
        val errors = listOfNotNull(
            ValidationError.LABEL_WIDTH_OUT_OF_RANGE.unless(labelWidthMm in SIDE_MM),
            ValidationError.LABEL_HEIGHT_OUT_OF_RANGE.unless(labelHeightMm in SIDE_MM),
            ValidationError.LABEL_MARGIN_OUT_OF_RANGE.unless(marginMm in SPACE_MM),
            ValidationError.LABEL_GAP_OUT_OF_RANGE.unless(gapMm in SPACE_MM),
        )
        if (errors.isNotEmpty()) return Validated.Invalid(errors.toSet())
        val page = LabelPage(labelWidthMm!!, labelHeightMm!!, marginMm!!, gapMm!!)
        // QR-14: checked once every value is in its range.
        return if (LabelLayout.fits(page)) Validated.Valid(page) else Validated.Invalid(setOf(ValidationError.LABELS_DO_NOT_FIT))
    }

    private companion object {
        /** QR-40: room for the notches, the QR code and the name. */
        val SIDE_MM = 40..200
        val SPACE_MM = 0..50

        fun ValidationError.unless(ok: Boolean): ValidationError? = if (ok) null else this

        operator fun IntRange.contains(value: Int?): Boolean = value != null && value in this
    }
}
