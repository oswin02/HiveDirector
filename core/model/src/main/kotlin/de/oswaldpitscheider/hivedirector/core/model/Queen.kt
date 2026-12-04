package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** QN-01: a queen with her pedigree. Lives in the beekeeping file and stays when her colony is deleted (ADR 0072). */
data class Queen(
    override val meta: RecordMeta,
    val studbookNumber: String? = null,
    /** Year the queen hatched; determines the marking colour (QN-02). */
    val year: Int? = null,
    val marked: Boolean? = null,
    val clipped: Boolean? = null,
    val breed: QueenBreed? = null,
    val line: String? = null,
    val origin: QueenOrigin? = null,
    val status: QueenStatus = QueenStatus.ACTIVE,
    val statusDate: LocalDate? = null,
    /** QN-05: an own queen (soft reference); not together with [motherText]. */
    val motherId: UUID? = null,
    /** QN-05: a mother from outside the operation; ends the pedigree (QN-08). */
    val motherText: String? = null,
    val father: QueenFather? = null,
    /** QN-06: an own queen as the father's source (soft reference). */
    val fatherQueenId: UUID? = null,
    val fatherText: String? = null,
    val mating: QueenMating? = null,
    /** QN-07: the name of the mating station. */
    val matingPlace: String? = null,
    val matingDate: LocalDate? = null,
    val notes: String? = null,
    /** Soft reference: the rearing series the queen was made from (RS-17, RS-19). */
    val rearingSeriesId: UUID? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val FIRST_YEAR = 2000
        const val NUMBER_MAX_LENGTH = 30
        const val TEXT_MAX_LENGTH = 60
    }
}

/** QN-10: a queen heading a colony from [from] until [to]; open while [to] is null. The colony is the parent. */
data class QueenAssignment(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val colonyId: UUID,
    /** Soft reference; deleting the queen deletes her assignments with her. */
    val queenId: UUID,
    val from: LocalDate,
    val to: LocalDate? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = colonyId
}

/** QN-01: the breed of a queen. */
enum class QueenBreed(override val code: String) : StableCode {
    CARNICA("CARNICA"),
    BUCKFAST("BUCKFAST"),
    LIGUSTICA("LIGUSTICA"),
    MELLIFERA("MELLIFERA"),
    OTHER("OTHER"),
    ;

    companion object {
        fun fromCode(code: String): QueenBreed? = stableCodeOf<QueenBreed>(code)
    }
}

/** QN-01: where a queen comes from. */
enum class QueenOrigin(override val code: String) : StableCode {
    OWN_REARING("OWN_REARING"),
    BREEDER("BREEDER"),
    MATING_STATION("MATING_STATION"),
    PURCHASED("PURCHASED"),
    SWARM("SWARM"),
    UNKNOWN("UNKNOWN"),
    ;

    companion object {
        fun fromCode(code: String): QueenOrigin? = stableCodeOf<QueenOrigin>(code)
    }
}

/** QN-03: the status of a queen. Can change between any two values. */
enum class QueenStatus(override val code: String) : StableCode {
    ACTIVE("ACTIVE"),
    REPLACED("REPLACED"),
    DEAD("DEAD"),
    SOLD("SOLD"),
    LOST("LOST"),
    ;

    companion object {
        fun fromCode(code: String): QueenStatus? = stableCodeOf<QueenStatus>(code)
    }
}

/** QN-06: what is known of the father. */
enum class QueenFather(override val code: String) : StableCode {
    /** Insemination with a known father. */
    QUEEN("QUEEN"),
    /** A colony or mating station of known drones. */
    DRONE_COLONY("DRONE_COLONY"),
    /** Own stand. */
    UNKNOWN("UNKNOWN"),
    ;

    companion object {
        fun fromCode(code: String): QueenFather? = stableCodeOf<QueenFather>(code)
    }
}

/** QN-07: how a queen was mated. */
enum class QueenMating(override val code: String) : StableCode {
    MATING_STATION("MATING_STATION"),
    OWN_STAND("OWN_STAND"),
    INSEMINATION("INSEMINATION"),
    ;

    companion object {
        fun fromCode(code: String): QueenMating? = stableCodeOf<QueenMating>(code)
    }
}
