package de.oswaldpitscheider.hivedirector.feature.labels

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import java.io.OutputStream
import javax.inject.Inject

/** Writes the label PDF (QR-10). Robolectric cannot create PDFs, so the UI tests replace it. */
fun interface LabelPdfWriter {
    /** Returns the number of pages written. */
    fun write(page: LabelPage, labels: List<LabelContent>, out: OutputStream): Int
}

class AndroidLabelPdfWriter @Inject constructor() : LabelPdfWriter {
    override fun write(page: LabelPage, labels: List<LabelContent>, out: OutputStream): Int = LabelPdf.write(page, labels, out)
}

@Module
@InstallIn(SingletonComponent::class)
interface LabelsModule {
    @Binds
    fun writer(impl: AndroidLabelPdfWriter): LabelPdfWriter
}
