package de.oswaldpitscheider.hivedirector.feature.harvest.book

import de.oswaldpitscheider.hivedirector.core.model.calculation.QualityBookReport

/** HQ-11: writes the operation book as a PDF file. The address of the file, or null when it could not be written. */
internal fun interface QualityBookExporter {
    suspend fun export(report: QualityBookReport): String?
}
