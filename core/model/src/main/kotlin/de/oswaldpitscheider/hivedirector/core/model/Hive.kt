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
    /** HT-01: a predefined type; never together with [ownTypeId]. */
    val type: HiveType? = null,
    /** HT-01: an own type of the operation, a soft reference (HT-06); never together with [type]. */
    val ownTypeId: UUID? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    /** HM-15: [name], or [number] if the name is empty. */
    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: number.value

    companion object {
        /** QR-41: a name is entered with at most this many characters, so it fits on the label. */
        const val NAME_ENTERED_MAX_LENGTH = 20
    }
}
