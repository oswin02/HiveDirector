package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** VL-01: a vehicle of the operation. Lives in the beekeeping file and holds no personal data (BU-09, ADR 0070). */
data class Vehicle(
    override val meta: RecordMeta,
    val name: String,
    /** The licence plate. */
    val plate: String? = null,
    /** An inactive vehicle is offered no more but stays on the trips. */
    val active: Boolean = true,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 60
    }
}
