package de.oswaldpitscheider.hivedirector.core.model.sync

import java.util.UUID

/**
 * The part of the data a sync file holds, each in a folder of its own (ADR 0032, ADR 0070, ADR 0076): the beekeeping
 * data the whole operation shares, the records of one person, and the business data of the management.
 */
sealed interface SyncArea {
    /** The sync file in the folder: `hivedirector-bees.json.gz` or `hivedirector-person-<person id>.json.gz` (BU-04). */
    val fileName: String

    data object Bees : SyncArea {
        override val fileName: String = "hivedirector-bees.json.gz"
    }

    data class Person(val id: UUID) : SyncArea {
        override val fileName: String get() = "hivedirector-person-$id.json.gz"
    }

    /**
     * SY-22: the older dated records of the beekeeping data, `hivedirector-bees-<year>.json.gz` next to the main file
     * (ADR 0090). It holds the kinds of [YearSplit.KINDS] dated in [year] and has no `devices`.
     */
    data class BeesYear(val year: Int) : SyncArea {
        override val fileName: String get() = "hivedirector-bees-$year.json.gz"
    }

    /** BU-10: income, expenses, products, customers and sales, in a folder only the management shares. */
    data object Business : SyncArea {
        override val fileName: String = "hivedirector-business.json.gz"
    }
}
