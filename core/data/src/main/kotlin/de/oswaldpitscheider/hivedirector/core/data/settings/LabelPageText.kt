package de.oswaldpitscheider.hivedirector.core.data.settings

import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.validation.LabelPageInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated

/** The label page as stored text, e.g. `60,65,10,0`: label width, label height, margin and gap in mm. */
internal object LabelPageText {
    fun format(page: LabelPage): String = listOf(page.labelWidthMm, page.labelHeightMm, page.marginMm, page.gapMm).joinToString(",")

    /** Null for text that is not a valid label page; the setting then falls back to the default. */
    fun parse(text: String): LabelPage? {
        val values = text.split(",").map { it.trim().toIntOrNull() ?: return null }
        if (values.size != 4) return null
        val (width, height, margin, gap) = values
        return (LabelPageInput(width, height, margin, gap).toLabelPage() as? Validated.Valid)?.value
    }
}
