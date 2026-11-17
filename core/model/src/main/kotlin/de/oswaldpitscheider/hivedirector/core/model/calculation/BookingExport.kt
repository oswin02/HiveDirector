package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** MO-09: the sums of one category in one month; a category is income or expense, so one of the two sums is zero. */
data class MonthCategorySums(val month: YearMonth, val category: BookingCategory, val incomeCents: Long, val expenseCents: Long)

/** MO-09: a receipt file of the export: its name in the ZIP and the key of its file on the device. */
data class ExportReceipt(val name: String, val fileKey: String)

/** MO-09: what an export holds, worked out before anything is written. */
data class BookingExportPlan(
    val csv: String,
    val summary: List<MonthCategorySums>,
    val sums: BookingSums,
    val receipts: List<ExportReceipt>,
)

/** MO-07, MO-09: a line of a sale with the names it shows; a sale is exported line by line, each with its own rate. */
data class SaleExportLine(val sale: Sale, val line: SaleLine, val productName: String, val customerName: String?)

/** MO-09, ADR 0075: the CSV table, the sums for the PDF report and the receipt names of the bookings and sales of a period. */
object BookingExport {
    /**
     * [header] names the columns date, type, category, subcategory, description, gross, VAT rate, net, VAT, source and
     * receipts. [source] and [saleSource] are the texts of the source column of a booking and of a sale line. Amounts are
     * written with a point and two decimals, so any program reads them; the app knows no tax regime.
     */
    fun plan(
        period: ExportPeriod,
        bookings: List<Booking>,
        subcategories: Map<UUID, String>,
        receipts: Map<UUID, List<Attachment>>,
        header: List<String>,
        category: (BookingCategory) -> String,
        type: (BookingType) -> String,
        source: String,
        sales: List<SaleExportLine> = emptyList(),
        saleSource: String = "",
    ): BookingExportPlan {
        val inPeriod = bookings.filter { !it.meta.isDeleted && it.date in period }
        val soldInPeriod = sales.filter { !it.sale.meta.isDeleted && !it.line.meta.isDeleted && it.sale.date in period }
        val items = (inPeriod.map { Item(it.date, it.meta.updatedAt, booking = it) } + soldInPeriod.map { Item(it.sale.date, it.line.meta.updatedAt, sale = it) })
            .sortedWith(compareBy<Item> { it.date }.thenBy { it.order })
        val planned = mutableListOf<ExportReceipt>()
        val csv = buildString {
            appendLine(header.joinToString(",") { Csv.field(it) })
            items.forEach { item ->
                val booking = item.booking
                val sold = item.sale
                val columns = when {
                    booking != null -> {
                        val names = receipts[booking.meta.id].orEmpty().filter { !it.meta.isDeleted }.sortedBy { it.position }.map { attachment ->
                            val name = "${booking.date}-${planned.size + 1}.${if (attachment.mimeType == Attachment.MIME_PDF) "pdf" else "jpg"}"
                            planned += ExportReceipt(name, attachment.fileKey)
                            name
                        }
                        val parts = booking.vatPermille?.let { VatAmounts.of(booking.amountCents, it) }
                        listOf(
                            booking.date.toString(), Csv.field(type(booking.type)), Csv.field(category(booking.category)),
                            Csv.field(booking.subcategoryId?.let(subcategories::get).orEmpty()), Csv.field(booking.description.orEmpty()),
                            euros(booking.amountCents), booking.vatPermille?.let(::percent).orEmpty(), parts?.let { euros(it.netCents) }.orEmpty(),
                            parts?.let { euros(it.vatCents) }.orEmpty(), Csv.field(source), Csv.field(names.joinToString(" ")),
                        )
                    }
                    sold != null -> {
                        val parts = SaleTotals.lineVat(sold.line)
                        val description = sold.productName + (sold.customerName?.let { " ($it)" } ?: "")
                        listOf(
                            sold.sale.date.toString(), Csv.field(type(BookingType.INCOME)), Csv.field(category(BookingCategory.HONEY_SALES)), "",
                            Csv.field(description), euros(SaleTotals.lineCents(sold.line)), sold.line.vatPermille?.let(::percent).orEmpty(),
                            parts?.let { euros(it.netCents) }.orEmpty(), parts?.let { euros(it.vatCents) }.orEmpty(), Csv.field(saleSource), "",
                        )
                    }
                    else -> error("An export item is a booking or a sale line")
                }
                appendLine(columns.joinToString(","))
            }
        }
        val income = mutableMapOf<Pair<YearMonth, BookingCategory>, Long>()
        val expense = mutableMapOf<Pair<YearMonth, BookingCategory>, Long>()
        inPeriod.forEach { b ->
            val key = YearMonth.from(b.date) to b.category
            if (b.type == BookingType.INCOME) income.merge(key, b.amountCents.toLong(), Long::plus) else expense.merge(key, b.amountCents.toLong(), Long::plus)
        }
        soldInPeriod.forEach { income.merge(YearMonth.from(it.sale.date) to BookingCategory.HONEY_SALES, SaleTotals.lineCents(it.line).toLong(), Long::plus) }
        val summary = (income.keys + expense.keys)
            .map { MonthCategorySums(it.first, it.second, income[it] ?: 0, expense[it] ?: 0) }
            .sortedWith(compareBy({ it.month }, { it.category.ordinal }))
        val bookingSums = BookingTotals.of(inPeriod)
        val sums = BookingSums(bookingSums.incomeCents + soldInPeriod.sumOf { SaleTotals.lineCents(it.line).toLong() }, bookingSums.expenseCents)
        return BookingExportPlan(csv, summary, sums, planned)
    }

    private class Item(val date: LocalDate, val order: Instant, val booking: Booking? = null, val sale: SaleExportLine? = null)

    private fun euros(cents: Int): String = "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"

    /** A rate in tenths of a percent: "10" for 100, "4.5" for 45. */
    private fun percent(permille: Int): String = if (permille % 10 == 0) (permille / 10).toString() else "${permille / 10}.${permille % 10}"
}

/** MO-09: writes files into a ZIP archive in the order given. */
object BookingZip {
    fun write(out: OutputStream, files: List<Pair<String, ByteArray>>) {
        ZipOutputStream(out).use { zip ->
            files.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }
}
