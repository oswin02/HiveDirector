package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** KO-01: how much of the Körung a result covers. */
enum class KoerungKind(override val code: String) : StableCode {
    FULL("FULL"),
    PARTIAL_1("PARTIAL_1"),
    PARTIAL_2("PARTIAL_2"),
    ;

    companion object {
        fun fromCode(code: String): KoerungKind? = stableCodeOf<KoerungKind>(code)
    }
}

/** KO-01: the samples whose individuals are counted. */
enum class KoerungSample { WORKERS, DRONES }

/** KO-02: a trait of a sample whose individuals are sorted into classes. */
enum class KoerungTrait(val sample: KoerungSample) {
    HAIR_LENGTH(KoerungSample.WORKERS),
    FELT_BAND(KoerungSample.WORKERS),
    WORKER_MARKS(KoerungSample.WORKERS),
    HAIR_COLOUR(KoerungSample.WORKERS),
    DRONE_MARKS(KoerungSample.DRONES),
}

/** KO-02: a class of a trait; the result stores how many individuals fall into it. */
enum class KoerungCount(override val code: String, val trait: KoerungTrait) : StableCode {
    HAIR_SHORT("HAIR_SHORT", KoerungTrait.HAIR_LENGTH),
    HAIR_MEDIUM("HAIR_MEDIUM", KoerungTrait.HAIR_LENGTH),
    HAIR_LONG("HAIR_LONG", KoerungTrait.HAIR_LENGTH),

    /** Broad felt band, F. */
    FELT_BROAD("FELT_BROAD", KoerungTrait.FELT_BAND),

    /** Equal felt band, ff. */
    FELT_EQUAL("FELT_EQUAL", KoerungTrait.FELT_BAND),

    /** Narrow felt band, f. */
    FELT_NARROW("FELT_NARROW", KoerungTrait.FELT_BAND),
    WORKER_MARK_OE("WORKER_MARK_OE", KoerungTrait.WORKER_MARKS),
    WORKER_MARK_E("WORKER_MARK_E", KoerungTrait.WORKER_MARKS),
    WORKER_MARK_R("WORKER_MARK_R", KoerungTrait.WORKER_MARKS),
    DRONE_MARK_OE("DRONE_MARK_OE", KoerungTrait.DRONE_MARKS),
    DRONE_MARK_E("DRONE_MARK_E", KoerungTrait.DRONE_MARKS),
    DRONE_MARK_R("DRONE_MARK_R", KoerungTrait.DRONE_MARKS),
    COLOUR_GREY("COLOUR_GREY", KoerungTrait.HAIR_COLOUR),
    COLOUR_YELLOW("COLOUR_YELLOW", KoerungTrait.HAIR_COLOUR),
    COLOUR_BROWN("COLOUR_BROWN", KoerungTrait.HAIR_COLOUR),
    COLOUR_BLACK("COLOUR_BLACK", KoerungTrait.HAIR_COLOUR),
    ;

    companion object {
        fun fromCode(code: String): KoerungCount? = stableCodeOf<KoerungCount>(code)

        /** The classes of [trait] in the order of the form. */
        fun of(trait: KoerungTrait): List<KoerungCount> = entries.filter { it.trait == trait }
    }
}

/** KO-01, KO-02: the result of a Körung of a queen. The queen is the parent. The app stores the means; it does not calculate them. */
data class KoerungResult(
    override val meta: RecordMeta,
    val queenId: UUID,
    val date: LocalDate,
    val kind: KoerungKind,
    /** Individuals of the sample "queen's wing". */
    val wingsQueen: Int? = null,
    val workers: Int? = null,
    val drones: Int? = null,
    val cubitalIndexHundredths: Int? = null,
    val hantelIndexHundredths: Int? = null,
    val discoidalShiftHundredths: Int? = null,
    val counts: Map<KoerungCount, Int> = emptyMap(),
) : SyncedRecord {
    override val parentId: UUID? get() = queenId

    /** The individuals of the sample [trait] is counted in, or null when the result does not give it. */
    fun sampleOf(trait: KoerungTrait): Int? = when (trait.sample) {
        KoerungSample.WORKERS -> workers
        KoerungSample.DRONES -> drones
    }

    companion object {
        const val DISCOIDAL_SHIFT_LIMIT = 100
    }
}
