package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/**
 * A record that is synced and merged by its [meta].
 * See docs/03-domain/data-model.md ("References") and ADR 0010.
 */
sealed interface SyncedRecord {
    val meta: RecordMeta

    /**
     * Target of the record's hard reference: deleting the parent deletes this record with it.
     * Null for records without a hard reference. Soft references are ordinary fields.
     */
    val parentId: UUID?
}
