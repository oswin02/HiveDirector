package de.oswaldpitscheider.hivedirector.feature.logbook

import android.graphics.pdf.PdfDocument
import de.oswaldpitscheider.hivedirector.core.ui.pdf.PdfLine
import de.oswaldpitscheider.hivedirector.core.ui.pdf.TextPagePdf
import java.io.File

/** VL-08: writes the pages of the logbook as a PDF, drawn by the shared text pages. */
internal object TripPdf {
    fun write(file: File, pages: List<List<PdfLine>>) {
        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, lines ->
                val page = document.startPage(PdfDocument.PageInfo.Builder(TextPagePdf.PAGE_WIDTH_PT, TextPagePdf.PAGE_HEIGHT_PT, index + 1).create())
                TextPagePdf.drawText(page.canvas, lines)
                document.finishPage(page)
            }
            file.parentFile?.mkdirs()
            file.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
    }
}
