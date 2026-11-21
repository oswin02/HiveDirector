package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** CB-02: combs and boxes given and taken at a colony on a day, as on a hive card; no inspection. */
data class CombChange(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val colonyId: UUID,
    /** Soft reference: the hive of the colony's placement on [date] (CB-03). */
    val hiveId: UUID? = null,
    val date: LocalDate,
    val changes: CombChanges,
    /** CB-02: the drone brood was cut out of the drone frame. */
    val droneBroodCut: Boolean = false,
    /** Soft reference: who did it (WA-02). */
    val personId: UUID? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId

    /** CB-07: the honey supers and drone frames in a colony. */
    data class Boxes(val honeySupers: Int, val droneFrames: Int)

    companion object {
        /** CB-07: the sums of the rows of all [records] of a colony. */
        fun boxesOf(records: List<CombChange>) = Boxes(
            honeySupers = records.sumOf { it.changes.honeySupers },
            droneFrames = records.sumOf { it.changes.droneFrames },
        )

        /** CB-08: the id of the record made from the combs of an inspection, the same on every device. */
        fun idFromInspection(inspectionId: UUID): UUID = UUID.nameUUIDFromBytes("comb-change:$inspectionId".toByteArray())
    }
}
