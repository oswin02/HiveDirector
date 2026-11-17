package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import java.util.UUID

/**
 * SA-08: the honey stock of one batch. Calculated, never stored (ADR 0077): [looseGrams] is what was harvested minus what
 * was filled into jars of a known size, sold loose or corrected; [jars] are the filled jars per size minus the sold and
 * corrected ones. A value may be negative; the stock is not blocked (SA-05).
 */
data class BatchStock(
    val batch: HarvestBatch,
    val looseGrams: Long,
    /** Jar size in grams to jars; sizes with no jars left are not in the map. */
    val jars: Map<Int, Int>,
    /** Jars of fillings without a jar size; they cannot be sold, only counted. */
    val unknownSizeJars: Int,
) {
    /** Whether anything is on stock or missing (stock not 0). */
    val hasStock: Boolean get() = looseGrams != 0L || jars.isNotEmpty()

    /** SA-08: more was filled or sold loose than was harvested. */
    val looseMissing: Boolean get() = looseGrams < 0

    /** SA-08: the jar sizes of which more jars were sold or corrected than were filled. */
    val sizesMissing: List<Int> get() = jars.filterValues { it < 0 }.keys.sortedDescending()
}

/** The totals over several batches (SA-09). The key is the honey type; null for batches without one. */
data class HoneyStockTotals(
    val looseGramsByType: Map<String?, Long>,
    val jarsByType: Map<String?, Map<Int, Int>>,
)

object HoneyStock {

    /** [exceptSale] leaves out the lines of a sale, so that editing it does not count them twice. */
    fun of(
        batch: HarvestBatch,
        entries: List<HarvestEntry>,
        extractions: List<HarvestExtraction>,
        fillings: List<HarvestFilling>,
        soldLines: List<SaleLine>,
        corrections: List<HoneyCorrection>,
        exceptSale: UUID? = null,
    ): BatchStock {
        val id = batch.meta.id
        val ownFillings = fillings.filter { it.batchId == id && !it.meta.isDeleted }
        val sold = soldLines.filter { it.batchId == id && !it.meta.isDeleted && it.saleId != exceptSale }
        val corrected = corrections.filter { it.batchId == id && !it.meta.isDeleted }

        var loose = HarvestTotals.batchTotal(batch, entries, extractions).value.toLong()
        val jars = mutableMapOf<Int, Int>()
        var unknown = 0
        ownFillings.forEach { filling ->
            val size = filling.jarGrams
            if (size == null) unknown += filling.jars else {
                loose -= size.toLong() * filling.jars
                jars.merge(size, filling.jars, Int::plus)
            }
        }
        sold.forEach { line ->
            val size = line.jarGrams
            if (size != null) jars.merge(size, line.jars ?: 0) { a, b -> a - b } else loose -= line.grams ?: 0
        }
        corrected.forEach { correction ->
            val size = correction.jarGrams
            if (size != null) jars.merge(size, correction.jars ?: 0) { a, b -> a - b } else loose -= correction.grams ?: 0
        }
        return BatchStock(batch, loose, jars.filterValues { it != 0 }, unknown)
    }

    /** SA-09: batches that are not emptied, or that still have stock. */
    fun listed(stocks: List<BatchStock>): List<BatchStock> = stocks.filter { it.batch.emptiedOn == null || it.hasStock }

    fun totals(stocks: List<BatchStock>): HoneyStockTotals {
        val loose = mutableMapOf<String?, Long>()
        val jars = mutableMapOf<String?, MutableMap<Int, Int>>()
        stocks.forEach { stock ->
            val type = stock.batch.honeyType
            if (stock.looseGrams != 0L) loose.merge(type, stock.looseGrams, Long::plus)
            stock.jars.forEach { (size, n) -> jars.getOrPut(type) { mutableMapOf() }.merge(size, n, Int::plus) }
        }
        return HoneyStockTotals(loose.filterValues { it != 0L }, jars.mapValues { (_, sizes) -> sizes.filterValues { it != 0 } }.filterValues { it.isNotEmpty() })
    }

    /** SA-05: how much of the product's size the batch has: jars, or grams for loose honey. */
    fun available(stock: BatchStock, jarGrams: Int?): Long = if (jarGrams == null) stock.looseGrams else (stock.jars[jarGrams] ?: 0).toLong()

    /** SA-05: the oldest batch with stock of the product's size and, when the product has one, its honey type. */
    fun suggested(stocks: List<BatchStock>, product: Product): BatchStock? = stocks
        .filter { stock ->
            available(stock, product.jarGrams) > 0 &&
                (product.honeyType == null || product.honeyType.equals(stock.batch.honeyType, ignoreCase = true))
        }
        .minWithOrNull(compareBy({ it.batch.date }, { it.batch.code }))
}
