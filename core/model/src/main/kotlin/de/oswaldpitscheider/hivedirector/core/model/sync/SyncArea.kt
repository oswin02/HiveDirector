package de.oswaldpitscheider.hivedirector.core.model.sync

import java.util.UUID

/**
 * The part of the data a sync file holds, each in a folder of its own (ADR 0032, ADR 0070): the beekeeping data the
 * whole operation shares, and the records of one person.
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
}
