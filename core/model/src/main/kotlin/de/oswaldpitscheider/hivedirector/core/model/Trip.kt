package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** VL-02: a trip with a vehicle. Lives in the file of the driver (BU-04). */
data class Trip(
    override val meta: RecordMeta,
    val personId: UUID,
    /** Soft reference to a vehicle of the beekeeping file (BU-07). */
    val vehicleId: UUID,
    /** Not in the future. */
    val date: LocalDate,
    /** Whole kilometres, at least 1; the difference of the readings when both are given (VL-03). */
    val distanceKm: Int,
    /** Odometer readings, both or none; [endKm] is not below [startKm]. */
    val startKm: Int? = null,
    val endKm: Int? = null,
    val fromApiaryId: UUID? = null,
    /** Free text when no apiary is chosen. */
    val fromText: String? = null,
    val toApiaryId: UUID? = null,
    val toText: String? = null,
    val purpose: String? = null,
    /** VL-07: the device that made the trip, as [TimeEntry.createdBy]. */
    val createdBy: UUID? = null,
    /** VL-10: the trip starts or ends at home; then no apiary and no text. No address is stored. */
    val fromHome: Boolean = false,
    val toHome: Boolean = false,
) : SyncedRecord {
    override val parentId: UUID? get() = null
}
