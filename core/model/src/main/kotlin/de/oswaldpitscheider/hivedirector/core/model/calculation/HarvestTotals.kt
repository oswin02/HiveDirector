package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry

/** Harvest amounts, calculated, never stored. */
object HarvestTotals {
    /**
     * Sum of the batch's live entries (HV-06), including entries of deleted colonies.
     * Throws [ArithmeticException] when the sum does not fit into [Grams].
     */
    fun batchTotal(batch: HarvestBatch, entries: List<HarvestEntry>): Grams =
        Grams(
            entries.filter { it.batchId == batch.meta.id && !it.meta.isDeleted }
                .fold(0) { sum, entry -> Math.addExact(sum, entry.amount.value) },
        )
}
