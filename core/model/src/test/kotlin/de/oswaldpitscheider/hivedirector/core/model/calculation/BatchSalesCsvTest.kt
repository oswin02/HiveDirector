package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// SA-12: the sales of a batch to customers, for a request of the authorities.
class BatchSalesCsvTest {

    private val header = listOf("date", "customer", "address", "product", "quantity", "batch")
    private val batch = UUID(0, 5)

    private fun line(sale: Sale, jars: Int?, grams: Int?, batchId: UUID = batch) =
        SaleLine(testMeta(), sale.meta.id, UUID(0, 2), batchId, if (jars != null) 500 else null, jars, grams, 800)

    private fun row(date: String, customer: String?, address: String?, jars: Int? = 24, grams: Int? = null, product: String = "Blütenhonig 500 g", batchId: UUID = batch): BatchSaleRow {
        val sale = Sale(testMeta(), LocalDate.parse(date), customer?.let { UUID(0, 7) })
        return BatchSaleRow(sale, line(sale, jars, grams, batchId), customer, address, product)
    }

    @Test
    fun `SA-12 the CSV lists the sales to customers of the batch, oldest first, with quantity and batch code`() {
        val csv = BatchSalesCsv.of(
            header, "2026-07-A", batch,
            listOf(row("2026-08-20", "Hofladen, Brixen", "Domplatz 1"), row("2026-08-02", "Anna", null, jars = null, grams = 2_500, product = "Waldhonig lose")),
            jarsLabel = { "$it jars" }, kilosLabel = { "$it kg" },
        ).lines()

        assertEquals(header.joinToString(","), csv[0])
        assertEquals("2026-08-02,Anna,,Waldhonig lose,2.5 kg,2026-07-A", csv[1])
        assertEquals("2026-08-20,\"Hofladen, Brixen\",Domplatz 1,Blütenhonig 500 g,24 jars,2026-07-A", csv[2])
    }

    @Test
    fun `SA-12 sales without a customer and lines of other batches are left out`() {
        val csv = BatchSalesCsv.of(
            header, "2026-07-A", batch,
            listOf(row("2026-08-02", null, null), row("2026-08-03", "Anna", null, batchId = UUID(0, 6)), row("2026-08-04", "Anna", null)),
            jarsLabel = { "$it jars" }, kilosLabel = { "$it kg" },
        ).lines().filter { it.isNotEmpty() }

        assertEquals(listOf(header.joinToString(","), "2026-08-04,Anna,,Blütenhonig 500 g,24 jars,2026-07-A"), csv)
    }

    @Test
    fun `SA-12 a name or address that looks like a formula is made safe`() {
        val csv = BatchSalesCsv.of(header, "A", batch, listOf(row("2026-08-04", "=cmd", "+49")), jarsLabel = { "$it" }, kilosLabel = { "$it" }).lines()

        assertEquals("2026-08-04,'=cmd,'+49,Blütenhonig 500 g,24,A", csv[1])
    }
}
