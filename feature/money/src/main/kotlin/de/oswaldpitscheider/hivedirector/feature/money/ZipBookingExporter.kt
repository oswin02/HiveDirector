package de.oswaldpitscheider.hivedirector.feature.money

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.oswaldpitscheider.hivedirector.core.model.calculation.BookingExport
import de.oswaldpitscheider.hivedirector.core.model.calculation.BookingZip
import de.oswaldpitscheider.hivedirector.core.model.calculation.Csv
import de.oswaldpitscheider.hivedirector.core.model.calculation.SaleExportLine
import de.oswaldpitscheider.hivedirector.core.model.calculation.ExportPeriod
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.BookingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuro
import de.oswaldpitscheider.hivedirector.core.ui.pdf.TextPagePdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * The ZIP of the bookings of a period in the app's cache (MO-09): the CSV table, the PDF report with the sums per month
 * and category, and the receipts in the folder `receipts`. The log gets a step without content (MO-12).
 */
internal class ZipBookingExporter(
    private val context: Context,
    private val bookings: BookingRepository,
    private val sales: SaleRepository,
    private val products: ProductRepository,
    private val customers: CustomerRepository,
    private val attachments: AttachmentRepository,
    private val files: AttachmentFiles,
    private val log: ErrorLog,
    /** Writes the pages of the report; the phone draws a PDF, a test without a device writes what it likes. */
    private val writePdf: (File, List<List<de.oswaldpitscheider.hivedirector.core.ui.pdf.PdfLine>>) -> Unit,
) : BookingExporter {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        bookings: BookingRepository,
        sales: SaleRepository,
        products: ProductRepository,
        customers: CustomerRepository,
        attachments: AttachmentRepository,
        files: AttachmentFiles,
        log: ErrorLog,
    ) : this(context, bookings, sales, products, customers, attachments, files, log, TextPagePdf::write)

    override suspend fun export(period: ExportPeriod): String? = withContext(Dispatchers.IO) {
        try {
            val subcategories = bookings.observeSubcategories().first().associate { it.meta.id to it.name }
            val receipts = attachments.observeAllLive().first().filter { it.bookingId != null }.groupBy { it.bookingId!! }
            val header = listOf(
                R.string.money_csv_date, R.string.money_csv_type, R.string.money_csv_category, R.string.money_csv_subcategory, R.string.money_csv_description,
                R.string.money_csv_gross, R.string.money_csv_vat_rate, R.string.money_csv_net, R.string.money_csv_vat, R.string.money_csv_source, R.string.money_csv_receipts,
            ).map(context::getString)
            val productNames = products.observeAll().first().associate { it.meta.id to it.name }
            val customerNames = customers.observeAll().first().associate { it.meta.id to it.name }
            val saleLines = sales.observeAll().first().flatMap { entry ->
                entry.lines.map { line ->
                    SaleExportLine(entry.sale, line, productNames[line.productId] ?: context.getString(R.string.money_unknown_product), entry.sale.customerId?.let { customerNames[it] ?: context.getString(R.string.money_unknown_customer) })
                }
            }
            val plan = BookingExport.plan(
                period, bookings.observeAll().first(), subcategories, receipts, header,
                category = { context.getString(it.labelRes()) },
                type = { context.getString(it.labelRes()) },
                source = context.getString(R.string.money_csv_source_booking),
                sales = saleLines,
                saleSource = context.getString(R.string.money_csv_source_sale),
            )
            val dir = File(context.cacheDir, "money").apply { mkdirs() }
            val pdf = File(dir, "report.pdf")
            writePdf(pdf, reportPages(period, plan))
            val entries = buildList {
                // A byte order mark lets a spreadsheet read the umlauts right.
                add("bookings.csv" to Csv.fileBytes(plan.csv))
                add("report.pdf" to pdf.readBytes())
                plan.receipts.forEach { receipt -> files.read(receipt.fileKey)?.let { add("receipts/${receipt.name}" to it) } }
            }
            val zip = File(dir, period.fileName)
            zip.outputStream().use { BookingZip.write(it, entries) }
            pdf.delete()
            log.step(Steps.BOOKINGS_EXPORTED)
            zip.absolutePath
        } catch (e: IOException) {
            log.error(ErrorArea.MONEY, e)
            null
        }
    }

    private fun reportPages(period: ExportPeriod, plan: de.oswaldpitscheider.hivedirector.core.model.calculation.BookingExportPlan): List<List<de.oswaldpitscheider.hivedirector.core.ui.pdf.PdfLine>> {
        val month = DateTimeFormatter.ofPattern("yyyy-MM")
        val rows = plan.summary.map { sums ->
            listOf(
                month.format(sums.month),
                context.getString(sums.category.labelRes()),
                sums.incomeCents.takeIf { it > 0 }?.let { formatEuro(it) }.orEmpty(),
                sums.expenseCents.takeIf { it > 0 }?.let { formatEuro(it) }.orEmpty(),
            )
        }
        val header = listOf(R.string.money_pdf_month, R.string.money_pdf_category, R.string.money_pdf_income, R.string.money_pdf_expenses).map(context::getString)
        val totals = listOf(
            context.getString(R.string.money_pdf_total_income, formatEuro(plan.sums.incomeCents)),
            context.getString(R.string.money_pdf_total_expenses, formatEuro(plan.sums.expenseCents)),
            context.getString(R.string.money_pdf_result, formatEuro(plan.sums.resultCents)),
        )
        return BookingPdfPages.of(
            context.getString(R.string.money_pdf_title),
            context.getString(R.string.money_export_period, period.from.toString(), period.to.toString()),
            context.getString(R.string.money_note),
            header, rows, totals, TextPagePdf.LINES_PER_PAGE,
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal interface MoneyFeatureModule {
    @Binds
    fun exporter(impl: ZipBookingExporter): BookingExporter
}
