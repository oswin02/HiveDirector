package de.oswaldpitscheider.hivedirector.feature.register

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterPurchaseRow
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterTreatmentRow
import de.oswaldpitscheider.hivedirector.core.model.calculation.RegisterYear
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import de.oswaldpitscheider.hivedirector.core.ui.pdf.TextPagePdf
import java.io.File
import java.io.IOException
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject

/** Makes the PDF of a year of the register (TR-05). */
interface RegisterExporter {
    /** The path of the PDF in the app's cache, or null when it could not be made. */
    suspend fun export(year: RegisterYear): String?
}

/** The register as a PDF: both tables, the receipts that are images as pages, the PDF receipts by name. */
internal class PdfRegisterExporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val attachments: AttachmentRepository,
    private val files: AttachmentFiles,
    private val log: ErrorLog,
) : RegisterExporter {

    override suspend fun export(year: RegisterYear): String? = withContext(Dispatchers.IO) {
        try {
            val dates = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            val ids = year.purchases.map { it.purchase.meta.id }.toSet()
            val receipts = attachments.observeAllLive().first().filter { it.purchaseId in ids }
                .sortedWith(compareBy({ year.purchases.indexOfFirst { row -> row.purchase.meta.id == it.purchaseId } }, { it.position }))
            val pdfReceipts = receipts.filter { it.mimeType == Attachment.MIME_PDF }
            val sections = listOf(
                PdfSection(
                    context.getString(R.string.register_treatments),
                    listOf(R.string.register_pdf_date, R.string.register_pdf_colony, R.string.register_product, R.string.register_pdf_dose, R.string.register_pdf_withdrawal, R.string.register_batch_number, R.string.register_supplier, R.string.register_pdf_person).map(context::getString),
                    year.treatments.map { treatmentCells(it, dates) },
                ),
                PdfSection(
                    context.getString(R.string.register_purchases),
                    listOf(R.string.register_pdf_date, R.string.register_product, R.string.register_active_ingredient, R.string.register_batch_number, R.string.register_supplier, R.string.register_quantity, R.string.register_pdf_receipts).map(context::getString),
                    year.purchases.map { purchaseCells(it, dates) },
                ),
                PdfSection(
                    context.getString(R.string.register_pdf_pdf_receipts),
                    listOf(context.getString(R.string.register_product), context.getString(R.string.register_pdf_file)),
                    pdfReceipts.map { receipt ->
                        listOf(year.purchases.first { it.purchase.meta.id == receipt.purchaseId }.purchase.product, receipt.fileName ?: context.getString(R.string.register_receipt_pdf))
                    },
                ),
            )
            val pages = RegisterPagination.pages(context.getString(R.string.register_pdf_title, year.year), context.getString(R.string.register_own_record), sections, TextPagePdf.LINES_PER_PAGE)
            val images = receipts.filter { it.mimeType != Attachment.MIME_PDF }.mapNotNull { files.read(it.fileKey) }
            val file = File(File(context.cacheDir, "register"), "treatment-register-${year.year}.pdf")
            RegisterPdf.write(file, pages, images)
            file.path
        } catch (e: IOException) {
            log.error(ErrorArea.REGISTER, e)
            null
        }
    }

    private fun treatmentCells(row: RegisterTreatmentRow, dates: DateTimeFormatter) = listOf(
        dates.format(row.treatment.date),
        row.colonyName.orEmpty(),
        row.treatment.product,
        row.treatment.dose.orEmpty(),
        context.resources.getQuantityString(R.plurals.register_withdrawal_days, row.treatment.withdrawalDays, row.treatment.withdrawalDays),
        row.purchase?.batchNumber.orEmpty(),
        row.purchase?.supplier.orEmpty(),
        row.personName.orEmpty(),
    )

    private fun purchaseCells(row: RegisterPurchaseRow, dates: DateTimeFormatter) = listOf(
        dates.format(row.purchase.purchasedOn),
        row.purchase.product,
        row.purchase.activeIngredient.orEmpty(),
        row.purchase.batchNumber.orEmpty(),
        row.purchase.supplier.orEmpty(),
        row.purchase.quantity.orEmpty(),
        row.receipts.takeIf { it > 0 }?.let { context.resources.getQuantityString(R.plurals.register_receipt_count, it, it) }.orEmpty(),
    )
}

@Module
@InstallIn(SingletonComponent::class)
internal interface RegisterModule {
    @Binds
    fun exporter(impl: PdfRegisterExporter): RegisterExporter
}
