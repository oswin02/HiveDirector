package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import java.time.LocalDate
import java.util.UUID

// One table per synced record type. No foreign keys (ADR 0017); reference columns are indexed.
// Enums are stored by their stable code, weights in grams, scales as numbers.

/** Since version 15 (QN-01): a queen with her pedigree; replaces the queen columns of the colony. */
@Entity(tableName = "queen", primaryKeys = ["id"], indices = [Index("motherId"), Index("fatherQueenId"), Index("rearingSeriesId")])
data class QueenEntity(
    @Embedded val meta: MetaColumns,
    val studbookNumber: String?,
    val year: Int?,
    val marked: Boolean?,
    val clipped: Boolean?,
    val breed: String?,
    val line: String?,
    val origin: String?,
    val status: String,
    val statusDate: LocalDate?,
    val motherId: UUID?,
    val motherText: String?,
    val father: String?,
    val fatherQueenId: UUID?,
    val fatherText: String?,
    val mating: String?,
    val matingPlace: String?,
    val matingDate: LocalDate?,
    val notes: String?,
    /** Since version 28 (RS-17). */
    val rearingSeriesId: UUID? = null,
)

/** Since version 15 (QN-10): a queen heading a colony. */
@Entity(tableName = "queen_assignment", primaryKeys = ["id"], indices = [Index("colonyId"), Index("queenId")])
data class QueenAssignmentEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val queenId: UUID,
    val fromDate: LocalDate,
    val toDate: LocalDate?,
)

/**
 * Since version 28 (RS-23): a mating station. [openings] is text like `6@07:00-09:00;3@18:00-19:30` (ISO weekday),
 * [openingDates] like `2027-06-03@17:00-18:30`; both empty for none.
 */
@Entity(tableName = "mating_station", primaryKeys = ["id"])
data class MatingStationEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val number: String?,
    val droneColony: String?,
    val droneLine: String?,
    val seasonStart: LocalDate?,
    val seasonEnd: LocalDate?,
    val openings: String,
    val openingDates: String,
    val meetingPoint: String?,
    val feeCents: Int?,
    val wardenName: String?,
    val wardenPhone: String?,
    val notes: String?,
)

/** Since version 28 (RS-01): a rearing series. [steps] is text like `DRONES:-25:0;FINISHER_PREPARE:-9:1` (code, day, on). */
@Entity(
    tableName = "rearing_series",
    primaryKeys = ["id"],
    indices = [Index("breederQueenId"), Index("starterColonyId"), Index("finisherColonyId"), Index("matingStationId"), Index("graftDate")],
)
data class RearingSeriesEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val graftDate: LocalDate,
    val breederQueenId: UUID?,
    val breederText: String?,
    val starterColonyId: UUID?,
    val finisherColonyId: UUID?,
    val grafted: Int?,
    val accepted: Int?,
    val capped: Int?,
    val hatched: Int?,
    val laying: Int?,
    val steps: String,
    val matingStationId: UUID?,
    val matingStationName: String?,
    val droneColony: String?,
    val cancelledDate: LocalDate?,
    val notes: String?,
)

/** Since version 28 (RS-14): a mating nuc of a series. */
@Entity(tableName = "rearing_cell", primaryKeys = ["id"], indices = [Index("seriesId"), Index("hiveId"), Index("queenId")])
data class RearingCellEntity(
    @Embedded val meta: MetaColumns,
    val seriesId: UUID,
    val hiveId: UUID?,
    val label: String?,
    val givenDate: LocalDate?,
    val outcome: String,
    val queenId: UUID?,
)

/** Since version 21 (CF-09): how a colony was formed. */
@Entity(tableName = "colony_formation", primaryKeys = ["id"], indices = [Index("colonyId"), Index("rearingSeriesId")])
data class ColonyFormationEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val kind: String,
    val date: LocalDate,
    val motherColonyId: UUID?,
    val broodFrames: Int?,
    val foodFrames: Int?,
    val queenGiven: String,
    val queenId: UUID?,
    val source: String?,
    val notes: String?,
    /** Since version 28 (RS-32). */
    val rearingSeriesId: UUID? = null,
)

/** Since version 19 (KO-01): a Körung result of a queen. [counts] is text like `HAIR_SHORT=35;HAIR_MEDIUM=15`. */
@Entity(tableName = "koerung_result", primaryKeys = ["id"], indices = [Index("queenId")])
data class KoerungResultEntity(
    @Embedded val meta: MetaColumns,
    val queenId: UUID,
    val date: LocalDate,
    val kind: String,
    val workers: Int?,
    val drones: Int?,
    val cubitalIndexHundredths: Int?,
    val hantelIndexHundredths: Int?,
    val discoidalShiftHundredths: Int?,
    val counts: String,
)

/** Since version 18 (BT-06): the yearly breeding assessment of a colony. */
@Entity(tableName = "breeding_assessment", primaryKeys = ["id"], indices = [Index("colonyId")])
data class BreedingAssessmentEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val year: Int,
    val springDevelopment: Int?,
    val earlyFlowStrength: Int?,
    val winteringIn: Int?,
    val winteringOut: Int?,
)
