package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** One inspection of a colony. */
data class Inspection(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val colonyId: UUID,
    /** Soft reference: the hive of the colony's placement on [date]. */
    val hiveId: UUID? = null,
    val date: LocalDate,
    val strength: Scale1to5? = null,
    val broodFrames: Int? = null,
    val eggsSeen: Boolean? = null,
    val openBroodSeen: Boolean? = null,
    val cappedBroodSeen: Boolean? = null,
    val queenSeen: Boolean? = null,
    val queenCells: QueenCells? = null,
    val queenlessSuspected: Boolean? = null,
    val foodStores: Scale1to5? = null,
    val notes: String? = null,
    /** Soft reference: who inspected (WA-02). */
    val personId: UUID? = null,
    /** BT-01: gentleness (Sanftmut). */
    val gentleness: TraitScore? = null,
    /** BT-01: calmness on the comb (Wabensitz). */
    val calmness: TraitScore? = null,
    /** BT-01: swarming tendency (Schwarmtrieb); 4 means no queen cells. */
    val swarmTendency: TraitScore? = null,
    /** IN-14: combs given and taken. */
    val combChanges: CombChanges = CombChanges.NONE,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId
}
