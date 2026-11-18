package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** BT-09: a needle test of a colony. The colony is the parent; its queen is the one assigned on [date] (QN-14). */
data class NeedleTest(
    override val meta: RecordMeta,
    val colonyId: UUID,
    val date: LocalDate,
    val cellsTested: Int,
    /** Cells completely cleared after 24 hours. */
    val cellsCleared: Int,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId

    companion object {
        const val DEFAULT_CELLS_TESTED = 100
    }
}

/** BT-10: a powdered sugar test of a colony; weights in tenths of a gram. */
data class SugarTest(
    override val meta: RecordMeta,
    val colonyId: UUID,
    val date: LocalDate,
    /** The container with the bees. */
    val grossWeightTenths: Int,
    val emptyWeightTenths: Int,
    val mites: Int,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId
}

/** BT-12: why a colony is excluded from breeding. */
enum class BreedingExclusion(override val code: String) : StableCode {
    CHALKBROOD("CHALKBROOD"),
    STONEBROOD("STONEBROOD"),
    OTHER("OTHER"),
    ;

    companion object {
        fun fromCode(code: String): BreedingExclusion? = stableCodeOf<BreedingExclusion>(code)
    }
}
