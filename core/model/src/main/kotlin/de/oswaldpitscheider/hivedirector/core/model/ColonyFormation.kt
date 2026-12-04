package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** CF-03: how a colony was formed. The first four are splits. */
enum class FormationKind(override val code: String, val isSplit: Boolean = false) : StableCode {
    /** Brutableger. */
    BROOD_SPLIT("BROOD_SPLIT", isSplit = true),

    /** Flugling. */
    FLYING_SPLIT("FLYING_SPLIT", isSplit = true),

    /** Kunstschwarm. */
    ARTIFICIAL_SWARM("ARTIFICIAL_SWARM", isSplit = true),

    /** Kehrschwarm. */
    SHAKEN_SWARM("SHAKEN_SWARM", isSplit = true),
    SWARM_CAUGHT("SWARM_CAUGHT"),
    PURCHASED("PURCHASED"),
    PACKAGE("PACKAGE"),
    MERGE("MERGE"),
    ;

    companion object {
        fun fromCode(code: String): FormationKind? = stableCodeOf<FormationKind>(code)
    }
}

/** CF-06: what the new colony got as its queen. */
enum class QueenGiven(override val code: String) : StableCode {
    CELL("CELL"),
    QUEEN("QUEEN"),
    NONE("NONE"),
    ;

    companion object {
        fun fromCode(code: String): QueenGiven? = stableCodeOf<QueenGiven>(code)
    }
}

/**
 * CF-09: how a colony was formed. The formed colony is the parent; for a merge it is the colony that stays. A colony has any
 * number of formations: the one that formed it and the merges into it.
 */
data class ColonyFormation(
    override val meta: RecordMeta,
    /** Hard reference: the formed colony, the parent. */
    val colonyId: UUID,
    val kind: FormationKind,
    val date: LocalDate,
    /** Soft reference: the colony it came from, or for a merge the colony that was merged in. */
    val motherColonyId: UUID? = null,
    val broodFrames: Int? = null,
    val foodFrames: Int? = null,
    val queenGiven: QueenGiven = QueenGiven.NONE,
    /** Soft reference: the queen given, only with [QueenGiven.QUEEN]. */
    val queenId: UUID? = null,
    /** From whom or where, for a purchase and a package. */
    val source: String? = null,
    val notes: String? = null,
    /** Soft reference: the rearing series of the queen cell, only with [QueenGiven.CELL] (RS-32). */
    val rearingSeriesId: UUID? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId

    companion object {
        val FRAMES = 0..30
        const val SOURCE_MAX_LENGTH = 60
    }
}
