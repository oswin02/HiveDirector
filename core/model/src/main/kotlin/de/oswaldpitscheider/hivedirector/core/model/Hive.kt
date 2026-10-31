package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** A physical box, identified by its QR code. The QR code is generated from [number] and the id, never stored. */
data class Hive(
    override val meta: RecordMeta,
    val number: HiveNumber,
    val name: String? = null,
    /** Soft reference: cleared when the apiary is deleted locally. */
    val apiaryId: UUID? = null,
    val status: HiveStatus = HiveStatus.ACTIVE,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    /** HM-15: [name], or [number] if the name is empty. */
    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: number.value
}
