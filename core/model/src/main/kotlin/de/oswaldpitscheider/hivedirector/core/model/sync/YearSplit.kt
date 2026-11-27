package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import java.time.LocalDate

/**
 * SY-22, ADR 0090: which records of the beekeeping data lie in the main file and which in the file of their year.
 * Only the dated kinds [KINDS] dated before the previous calendar year move out; tombstones and every other record stay.
 */
object YearSplit {
    /** The kinds that grow every year and are rarely changed after a year. */
    val KINDS: List<RecordKind> = listOf(RecordKind.INSPECTION, RecordKind.TREATMENT, RecordKind.NEEDLE_TEST, RecordKind.SUGAR_TEST, RecordKind.COMB_CHANGE, RecordKind.FEEDING)

    data class Split(val main: List<SyncItem>, val years: Map<Int, List<SyncItem>>)

    /** The year of the file the [item] belongs to on [today], or null for the main file. */
    fun yearOf(item: SyncItem, today: LocalDate): Int? {
        if (item !is SyncItem.Live || item.meta.isDeleted) return null
        val year = when (val record = item.record) {
            is Inspection -> record.date.year
            is Treatment -> record.date.year
            is NeedleTest -> record.date.year
            is SugarTest -> record.date.year
            is CombChange -> record.date.year
            is Feeding -> record.date.year
            else -> return null
        }
        return year.takeIf { it < today.year - 1 }
    }

    fun split(items: List<SyncItem>, today: LocalDate): Split {
        val years = items.groupBy { yearOf(it, today) }
        return Split(main = years[null].orEmpty(), years = years.filterKeys { it != null }.mapKeys { it.key!! })
    }
}
