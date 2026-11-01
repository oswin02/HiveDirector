package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord

/** One record as the sync sees it: with its content, or a tombstone from the file without content. */
sealed interface SyncItem {
    val kind: RecordKind
    val meta: RecordMeta

    /** A record with content. Locally it may be deleted and still keep its content. */
    data class Live(val record: SyncedRecord) : SyncItem {
        override val kind: RecordKind get() = RecordKind.of(record)
        override val meta: RecordMeta get() = record.meta
    }

    /** A deleted record as the file stores it: common fields only. */
    data class Tombstone(override val kind: RecordKind, override val meta: RecordMeta) : SyncItem {
        init {
            require(meta.isDeleted) { "A tombstone needs deletedAt" }
        }
    }
}

/** The item as the file stores it: a deleted record loses its content. */
fun SyncItem.asInFile(): SyncItem =
    if (this is SyncItem.Live && meta.isDeleted) SyncItem.Tombstone(kind, meta) else this
