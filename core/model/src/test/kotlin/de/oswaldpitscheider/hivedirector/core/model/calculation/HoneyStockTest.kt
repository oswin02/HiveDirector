package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// SA-05, SA-08, SA-09: the honey stock of a batch is calculated from its harvest, fillings, sales and corrections.
class HoneyStockTest {

    private fun batch(code: String, date: String, honeyType: String? = "Blütenhonig", emptiedOn: String? = null) =
        HarvestBatch(testMeta(), code, LocalDate.parse(date), honeyType = honeyType, emptiedOn = emptiedOn?.let(LocalDate::parse))

    private val july = batch("L26A01", "2026-07-10")

    private fun entry(batch: HarvestBatch, grams: Int) = HarvestEntry(testMeta(), batch.meta.id, null, Grams(grams))
    private fun extraction(batch: HarvestBatch, grams: Int) = HarvestExtraction(testMeta(), batch.meta.id, LocalDate.parse("2026-07-10"), null, Grams(grams))
    private fun filling(batch: HarvestBatch, jars: Int, jarGrams: Int?) = HarvestFilling(testMeta(), batch.meta.id, LocalDate.parse("2026-07-20"), jars, jarGrams = jarGrams)
    private fun jarsSold(batch: HarvestBatch, jars: Int, jarGrams: Int, sale: UUID = UUID(0, 1)) = SaleLine(testMeta(), sale, UUID(0, 2), batch.meta.id, jarGrams, jars, null, 800)
    private fun looseSold(batch: HarvestBatch, grams: Int, sale: UUID = UUID(0, 1)) = SaleLine(testMeta(), sale, UUID(0, 2), batch.meta.id, null, null, grams, 1_600)
    private fun jarsCorrected(batch: HarvestBatch, jars: Int, jarGrams: Int) =
        HoneyCorrection(testMeta(), batch.meta.id, LocalDate.parse("2026-08-02"), jarGrams, jars, null, HoneyCorrectionReason.BREAKAGE)
    private fun looseCorrected(batch: HarvestBatch, grams: Int) =
        HoneyCorrection(testMeta(), batch.meta.id, LocalDate.parse("2026-08-02"), null, null, grams, HoneyCorrectionReason.OWN_USE)

    private fun stock(
        batch: HarvestBatch = july,
        entries: List<HarvestEntry> = emptyList(),
        extractions: List<HarvestExtraction> = emptyList(),
        fillings: List<HarvestFilling> = emptyList(),
        sold: List<SaleLine> = emptyList(),
        corrections: List<HoneyCorrection> = emptyList(),
        exceptSale: UUID? = null,
    ) = HoneyStock.of(batch, entries, extractions, fillings, sold, corrections, exceptSale)

    /** A batch with [loose] grams harvested, jars filled per size and jars sold per size. */
    private fun stockOf(b: HarvestBatch, loose: Int = 0, filled: Map<Int, Int> = emptyMap(), soldJars: Map<Int, Int> = emptyMap()) = HoneyStock.of(
        b,
        if (loose > 0) listOf(entry(b, loose)) else emptyList(),
        emptyList(),
        filled.map { (size, n) -> filling(b, n, size) },
        soldJars.map { (size, n) -> jarsSold(b, n, size) },
        emptyList(),
    )

    @Test
    fun `SA-08 the loose honey is the batch total minus the filled jars, the loose sales and the corrections in grams`() {
        val result = stock(
            entries = listOf(entry(july, 40_000)),
            extractions = listOf(extraction(july, 20_000)),
            fillings = listOf(filling(july, 40, 500)),
            sold = listOf(looseSold(july, 2_500)),
            corrections = listOf(looseCorrected(july, 1_000)),
        )

        assertEquals(60_000L - 20_000L - 2_500L - 1_000L, result.looseGrams)
    }

    @Test
    fun `SA-08 the jars of a size are the filled jars minus the sold and the corrected jars of that size`() {
        val result = stock(
            fillings = listOf(filling(july, 40, 500), filling(july, 20, 250), filling(july, 10, 500)),
            sold = listOf(jarsSold(july, 24, 500), jarsSold(july, 5, 250)),
            corrections = listOf(jarsCorrected(july, 2, 500)),
        )

        assertEquals(mapOf(500 to 24, 250 to 15), result.jars)
    }

    @Test
    fun `SA-08 a filling without a jar size counts as jars of unknown size and takes nothing from the loose honey`() {
        val result = stock(entries = listOf(entry(july, 10_000)), fillings = listOf(filling(july, 12, null), filling(july, 4, null)))

        assertEquals(16, result.unknownSizeJars)
        assertEquals(10_000L, result.looseGrams)
        assertEquals(emptyMap<Int, Int>(), result.jars)
    }

    @Test
    fun `SA-08 the stock may become negative and the calculation says so`() {
        val result = stock(entries = listOf(entry(july, 1_000)), fillings = listOf(filling(july, 10, 500)), sold = listOf(jarsSold(july, 12, 500)))

        assertEquals(-4_000L, result.looseGrams)
        assertEquals(mapOf(500 to -2), result.jars)
        assertTrue(result.hasStock)
    }

    @Test
    fun `SA-10 an inventory that found more has negative jars and adds them`() {
        val result = stock(fillings = listOf(filling(july, 10, 500)), corrections = listOf(jarsCorrected(july, -3, 500)))

        assertEquals(mapOf(500 to 13), result.jars)
    }

    @Test
    fun `SA-08 deleted records and records of other batches are not counted`() {
        val other = batch("L26A02", "2026-08-10")
        val gone = jarsSold(july, 5, 500).let { it.copy(meta = it.meta.delete(Instant.parse("2026-08-01T10:00:00Z"), it.meta.updatedBy)) }

        val result = stock(
            entries = listOf(entry(july, 10_000), entry(other, 99_000)),
            fillings = listOf(filling(july, 10, 500), filling(other, 50, 500)),
            sold = listOf(gone, jarsSold(other, 5, 500)),
        )

        assertEquals(5_000L, result.looseGrams)
        assertEquals(mapOf(500 to 10), result.jars)
    }

    @Test
    fun `SA-08 the lines of a sale can be left out, so that its own lines do not count against an edit`() {
        val sale = UUID(0, 9)

        val result = stock(fillings = listOf(filling(july, 24, 500)), sold = listOf(jarsSold(july, 10, 500, sale), jarsSold(july, 4, 500)), exceptSale = sale)

        assertEquals(mapOf(500 to 20), result.jars)
    }

    private val now = Instant.parse("2026-11-25T08:00:00Z")

    @Test
    fun `SA-09 a batch is listed when it is not emptied or when it still has stock`() {
        val emptiedButStocked = stockOf(batch("A", "2026-07-01", emptiedOn = "2026-08-01"), loose = 100)
        val emptiedAndGone = stockOf(batch("B", "2026-07-01", emptiedOn = "2026-08-01"))
        val openAndEmpty = stockOf(batch("C", "2026-07-01"))

        // The test records were changed on 2026-05-01, long ago; C is hidden by the 90 days, so it is checked right after.
        val soon = Instant.parse("2026-05-02T08:00:00Z")
        assertEquals(listOf("A", "C"), HoneyStock.listed(listOf(emptiedButStocked, emptiedAndGone, openAndEmpty), soon).map { it.batch.code })
    }

    @Test
    fun `SA-09 a batch without stock that is not emptied disappears 90 days after its last change`() {
        val empty = stockOf(batch("C", "2026-07-01"))
        val changed = empty.lastChange

        assertEquals(1, HoneyStock.listed(listOf(empty), changed.plus(Duration.ofDays(89))).size)
        assertEquals(0, HoneyStock.listed(listOf(empty), changed.plus(Duration.ofDays(91))).size)
    }

    @Test
    fun `SA-09 a batch with stock stays listed however long ago it was changed`() {
        val stocked = stockOf(batch("A", "2026-07-01"), loose = 100)

        assertEquals(1, HoneyStock.listed(listOf(stocked), now.plus(Duration.ofDays(900))).size)
    }

    @Test
    fun `SA-09 the last change is the latest change of the batch or of what belongs to it, deleted records included`() {
        val b = batch("A", "2026-07-01")
        val late = Instant.parse("2026-09-01T08:00:00Z")
        val sale = jarsSold(b, 1, 500).let { it.copy(meta = it.meta.copy(updatedAt = late)) }

        val result = HoneyStock.of(b, listOf(entry(b, 1_000)), emptyList(), emptyList(), listOf(sale), emptyList())

        assertEquals(late, result.lastChange)
    }

    @Test
    fun `SA-09 the totals are per honey type and jar size, loose honey per type`() {
        val a = stockOf(batch("A", "2026-07-01", "Blüte"), loose = 10_000, filled = mapOf(500 to 10))
        val b = stockOf(batch("B", "2026-08-01", "Blüte"), loose = 3_750, filled = mapOf(500 to 6, 250 to 3))
        val c = stockOf(batch("C", "2026-08-05", null), loose = 2_000)

        val totals = HoneyStock.totals(listOf(a, b, c))

        assertEquals(mapOf<String?, Long>("Blüte" to 5_000L, null to 2_000L), totals.looseGramsByType)
        assertEquals(mapOf<String?, Map<Int, Int>>("Blüte" to mapOf(500 to 16, 250 to 3)), totals.jarsByType)
    }

    private fun product(jarGrams: Int?, honeyType: String?) = Product(testMeta(), "P", honeyType, jarGrams, 800)

    @Test
    fun `SA-05 the batch suggested is the oldest one with stock of the size and the honey type of the product`() {
        val old = stockOf(batch("A", "2026-06-01", "Blüte"), filled = mapOf(500 to 10), soldJars = mapOf(500 to 10))
        val middle = stockOf(batch("B", "2026-07-01", "Akazie"), filled = mapOf(500 to 10))
        val newer = stockOf(batch("C", "2026-08-01", "Blüte"), filled = mapOf(500 to 10))
        val newest = stockOf(batch("D", "2026-09-01", "Blüte"), filled = mapOf(250 to 10))
        val all = listOf(newest, newer, middle, old)

        assertEquals("C", HoneyStock.suggested(all, product(500, "Blüte"))?.batch?.code)
        assertEquals("B", HoneyStock.suggested(all, product(500, null))?.batch?.code)
        assertEquals("D", HoneyStock.suggested(all, product(250, "blüte"))?.batch?.code)
        assertNull(HoneyStock.suggested(all, product(1_000, null)))
    }

    @Test
    fun `SA-05 loose honey is suggested from the oldest batch with loose honey`() {
        val a = stockOf(batch("A", "2026-06-01"), loose = 5_000, filled = mapOf(500 to 10))
        val b = stockOf(batch("B", "2026-07-01"), loose = 3_000)

        assertEquals("B", HoneyStock.suggested(listOf(a, b), product(null, null))?.batch?.code)
    }

    @Test
    fun `SA-05 the amount available is the jars of the size, or the loose grams`() {
        val s = stock(entries = listOf(entry(july, 10_000)), fillings = listOf(filling(july, 10, 500)))

        assertEquals(10L, HoneyStock.available(s, jarGrams = 500))
        assertEquals(0L, HoneyStock.available(s, jarGrams = 250))
        assertEquals(5_000L, HoneyStock.available(s, jarGrams = null))
        assertFalse(s.looseGrams < 0)
    }

    @Test
    fun `SA-08 a negative stock names the loose honey that is missing and the jar sizes that are missing`() {
        val missing = stock(entries = listOf(entry(july, 1_000)), fillings = listOf(filling(july, 10, 500), filling(july, 4, 250)), sold = listOf(jarsSold(july, 12, 500)))
        val fine = stock(entries = listOf(entry(july, 9_000)), fillings = listOf(filling(july, 10, 500)))

        assertTrue(missing.looseMissing)
        assertEquals(listOf(500), missing.sizesMissing)
        assertFalse(fine.looseMissing)
        assertEquals(emptyList<Int>(), fine.sizesMissing)
    }
}
