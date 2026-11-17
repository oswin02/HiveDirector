package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import java.math.BigDecimal
import java.util.UUID

/** One line of a sale with what the CSV needs of the customer and the product; null customer: a sale without customer. */
data class BatchSaleRow(
    val sale: Sale,
    val line: SaleLine,
    val customerName: String?,
    val customerAddress: String?,
    val productName: String,
)

/** SA-12: the sales of a batch to customers, so that the customers can be named when the authorities ask. */
object BatchSalesCsv {
    fun of(
        header: List<String>,
        batchCode: String,
        batchId: UUID,
        rows: List<BatchSaleRow>,
        jarsLabel: (Int) -> String,
        kilosLabel: (String) -> String,
    ): String {
        val lines = rows
            .filter { it.customerName != null && it.line.batchId == batchId && !it.line.meta.isDeleted && !it.sale.meta.isDeleted }
            .sortedBy { it.sale.date }
            .map { row ->
                val line = row.line
                val quantity = line.jars?.let(jarsLabel) ?: kilosLabel(BigDecimal(line.grams ?: 0).movePointLeft(3).stripTrailingZeros().toPlainString())
                listOf(row.sale.date.toString(), row.customerName.orEmpty(), row.customerAddress.orEmpty(), row.productName, quantity, batchCode)
                    .joinToString(",") { Csv.field(it) }
            }
        return (listOf(header.joinToString(",") { Csv.field(it) }) + lines).joinToString("\n", postfix = "\n")
    }
}
