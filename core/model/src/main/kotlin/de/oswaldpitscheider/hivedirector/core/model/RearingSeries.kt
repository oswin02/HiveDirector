package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** RS-05: the colony a step is about, whose task gets that colony (RS-06, RS-07). */
enum class StepColony { STARTER, FINISHER }

/**
 * RS-05: the steps of a rearing series in the order of the table, with the day, colony and on state a series takes
 * when no series was saved before. The day counts from the day of grafting; for [FROM_STATION] it counts from
 * [TO_STATION] (RS-28). Titles and notes of the tasks belong to the screens (they are in the language of the app).
 */
enum class RearingStep(override val code: String, val day: Int, val colony: StepColony?, val on: Boolean) : StableCode {
    DRONES("DRONES", -25, null, on = false),
    FINISHER_PREPARE("FINISHER_PREPARE", -9, StepColony.FINISHER, on = true),
    STARTER_PREPARE("STARTER_PREPARE", -1, StepColony.STARTER, on = true),
    GRAFT("GRAFT", 0, StepColony.STARTER, on = true),
    ACCEPTANCE("ACCEPTANCE", 1, StepColony.STARTER, on = true),
    CAPPING("CAPPING", 5, StepColony.FINISHER, on = true),
    CELLS_OUT("CELLS_OUT", 10, StepColony.FINISHER, on = true),
    EMERGENCE("EMERGENCE", 12, null, on = true),
    TO_STATION("TO_STATION", 15, null, on = false),
    FROM_STATION("FROM_STATION", 14, null, on = false),
    LAYING("LAYING", 28, null, on = true),
    ;

    /** RS-27, RS-28: the step is placed on an opening day of the mating station. */
    val atStation: Boolean get() = this == TO_STATION || this == FROM_STATION

    /** RS-28: the day of the step comes from the mating station of a series: the station steps and the eggs. */
    val placedByStation: Boolean get() = atStation || this == LAYING

    companion object {
        fun fromCode(code: String): RearingStep? = stableCodeOf<RearingStep>(code)

        /** RS-05: the table, for a series when none was saved before. */
        fun table(): List<RearingStepPlan> = entries.map { RearingStepPlan(it, it.day, it.on) }
    }
}

/** RS-05: what a series keeps of one step: its day (−60 to +60) and whether it is switched on. */
data class RearingStepPlan(val step: RearingStep, val day: Int, val on: Boolean)

/**
 * RS-01: one round of grafting (ADR 0112). Its steps become ordinary tasks that refer to it (RS-06); its mating nucs are
 * [RearingCell]s. All references are soft.
 */
data class RearingSeries(
    override val meta: RecordMeta,
    val name: String,
    /** May be in the future. */
    val graftDate: LocalDate,
    /** Soft reference: an own queen; not together with [breederText]. */
    val breederQueenId: UUID? = null,
    /** A breeder queen from outside, up to [BREEDER_TEXT_MAX_LENGTH] characters. */
    val breederText: String? = null,
    /** Soft reference. */
    val starterColonyId: UUID? = null,
    /** Soft reference; may be the starter. */
    val finisherColonyId: UUID? = null,
    /** RS-12: the counts, each 0 or more and none above the nearest earlier one entered. */
    val grafted: Int? = null,
    val accepted: Int? = null,
    val capped: Int? = null,
    val hatched: Int? = null,
    /** RS-16: not stored while the series has mating nucs; their outcomes count instead. */
    val laying: Int? = null,
    /** RS-05: the day and on state of each step, in the order of [RearingStep]. */
    val steps: List<RearingStepPlan> = RearingStep.table(),
    /** Soft reference (RS-27). */
    val matingStationId: UUID? = null,
    /** RS-27, RS-30: the name copied from the station, the mating place of its queens even after the station is gone. */
    val matingStationName: String? = null,
    /** RS-27: the drone colony copied from the station, kept when the station changes or is deleted (RS-26). */
    val droneColony: String? = null,
    /** RS-08: not in the future. */
    val cancelledDate: LocalDate? = null,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    /** The plan of [step], or null when the series does not know it. */
    fun plan(step: RearingStep): RearingStepPlan? = steps.firstOrNull { it.step == step }

    companion object {
        const val NAME_MAX_LENGTH = 40
        const val BREEDER_TEXT_MAX_LENGTH = 60
        const val DRONE_COLONY_MAX_LENGTH = 30
        const val MATING_STATION_NAME_MAX_LENGTH = MatingStation.NAME_MAX_LENGTH
        val GRAFTED = 1..500
        val DAYS = -60..60
    }
}

/** RS-14: what became of a mating nuc. */
enum class RearingOutcome(override val code: String) : StableCode {
    OPEN("OPEN"),
    LAYING("LAYING"),
    FAILED("FAILED"),
    ;

    companion object {
        fun fromCode(code: String): RearingOutcome? = stableCodeOf<RearingOutcome>(code)
    }
}

/**
 * RS-14: a mating nuc of a series (ADR 0112): a hive of the type mating nuc or a free number, exactly one of them. It is no
 * colony. The series is the parent (RS-08, RS-21).
 */
data class RearingCell(
    override val meta: RecordMeta,
    /** Hard reference: the parent. */
    val seriesId: UUID,
    /** Soft reference: a hive of the type mating nuc. */
    val hiveId: UUID? = null,
    /** A free number, up to [LABEL_MAX_LENGTH] characters. */
    val label: String? = null,
    /** The day the cell or queen was given; not in the future. */
    val givenDate: LocalDate? = null,
    val outcome: RearingOutcome = RearingOutcome.OPEN,
    /** Soft reference: the queen made from this nuc (RS-18). */
    val queenId: UUID? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = seriesId

    companion object {
        const val LABEL_MAX_LENGTH = 20
    }
}
