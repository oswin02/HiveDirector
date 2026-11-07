package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypePrefixes
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelLayout
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage

/** QR-40: room for the notches, the QR code and the name. */
private val SIDE_MM = 40..200

/**
 * HT-13: a label size typed in whole mm, both sides or none, each 40–200, with which a label fits on A4 with the
 * margin and gap of [page] (QR-14); null when both are empty. Read inside `thenBuild`.
 */
internal fun Checks.optionalLabelSize(widthText: String?, heightText: String?, page: LabelPage): Checked<LabelSize>? {
    val width = parseWholeNumber(widthText.orEmpty())
    val height = parseWholeNumber(heightText.orEmpty())
    if (width is Validated.Invalid || height is Validated.Invalid) {
        check(false, ValidationError.NUMBER_INVALID_FORMAT)
        return Checked(null)
    }
    val w = (width as Validated.Valid).value
    val h = (height as Validated.Valid).value
    if (w == null && h == null) return null
    if (w == null || h == null) {
        check(false, ValidationError.LABEL_SIZE_INCOMPLETE)
        return Checked(null)
    }
    check(w in SIDE_MM, ValidationError.LABEL_WIDTH_OUT_OF_RANGE)
    check(h in SIDE_MM, ValidationError.LABEL_HEIGHT_OUT_OF_RANGE)
    if (w in SIDE_MM && h in SIDE_MM) check(LabelLayout.fits(page.copy(labelWidthMm = w, labelHeightMm = h)), ValidationError.LABELS_DO_NOT_FIT)
    return Checked(LabelSize(w, h))
}

/** HT-14: a prefix trimmed, 1–10 characters, without `|` (HM-11); null when empty. */
internal fun Checks.optionalPrefix(text: String?): String? {
    val prefix = normalizeText(text) ?: return null
    check(prefix.length <= HiveTypePrefixes.MAX_LENGTH, ValidationError.PREFIX_TOO_LONG)
    check('|' !in prefix, ValidationError.PREFIX_INVALID)
    return prefix
}
