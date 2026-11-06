package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import java.util.UUID

/** Which removals went into which extraction (HV-21, HV-22), calculated from their `extractionId`. */
object HarvestRemovals {
    /** HV-21, HV-24: the removals that are in no extraction, or in one that was deleted. */
    fun open(removals: List<HarvestRemoval>, extractions: List<HarvestExtraction>): List<HarvestRemoval> {
        val live = extractions.filterNot { it.meta.isDeleted }.map { it.meta.id }.toSet()
        return removals.filter { it.extractionId == null || it.extractionId !in live }
    }

    /** HV-22: the removals of one extraction. */
    fun of(extractionId: UUID, removals: List<HarvestRemoval>): List<HarvestRemoval> = removals.filter { it.extractionId == extractionId }

    /** HV-22: the sum of the amounts known; removals without an amount add nothing. */
    fun estimatedSum(removals: List<HarvestRemoval>): Grams = Grams(removals.sumOf { it.amount?.value ?: 0 })
}
