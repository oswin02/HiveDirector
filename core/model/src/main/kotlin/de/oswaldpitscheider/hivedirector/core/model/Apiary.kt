package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** A location with hives. */
data class Apiary(
    override val meta: RecordMeta,
    val name: String,
    val locationText: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null
}
