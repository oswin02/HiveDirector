package de.oswaldpitscheider.hivedirector.core.model

/** CB-02: the rows of combs and boxes given or taken, in the order of the form. */
enum class CombKind { COMBS, FOUNDATION, BROOD_COMBS, FOOD_COMBS, DRONE_FRAMES, HONEY_SUPERS }

/**
 * CB-02: the combs and boxes given (+) and taken (−) at a colony, per kind, as on a hive card. 0 is none; a value of 0
 * is stored as empty.
 */
data class CombChanges(
    val combs: Int = 0,
    val foundation: Int = 0,
    val broodCombs: Int = 0,
    val foodCombs: Int = 0,
    val droneFrames: Int = 0,
    val honeySupers: Int = 0,
) {
    operator fun get(kind: CombKind): Int = when (kind) {
        CombKind.COMBS -> combs
        CombKind.FOUNDATION -> foundation
        CombKind.BROOD_COMBS -> broodCombs
        CombKind.FOOD_COMBS -> foodCombs
        CombKind.DRONE_FRAMES -> droneFrames
        CombKind.HONEY_SUPERS -> honeySupers
    }

    fun with(kind: CombKind, value: Int): CombChanges = when (kind) {
        CombKind.COMBS -> copy(combs = value)
        CombKind.FOUNDATION -> copy(foundation = value)
        CombKind.BROOD_COMBS -> copy(broodCombs = value)
        CombKind.FOOD_COMBS -> copy(foodCombs = value)
        CombKind.DRONE_FRAMES -> copy(droneFrames = value)
        CombKind.HONEY_SUPERS -> copy(honeySupers = value)
    }

    /** CB-02: every row from −30 to +30. */
    val inRange: Boolean get() = CombKind.entries.all { get(it) in RANGE }

    /** CB-06: the rows other than 0 with their value, in the order of the form. */
    val entries: List<Pair<CombKind, Int>> get() = CombKind.entries.map { it to get(it) }.filter { it.second != 0 }

    val isEmpty: Boolean get() = this == NONE

    companion object {
        val NONE = CombChanges()

        /** CB-02 */
        val RANGE = -30..30

        /** CB-06: "+2", "−1" with the minus sign, "0". */
        fun signed(value: Int): String = when {
            value > 0 -> "+$value"
            value < 0 -> "−${-value}"
            else -> "0"
        }

        /** The stored columns in the order of [CombKind]: null for 0. */
        fun of(vararg columns: Int?): CombChanges {
            require(columns.size == CombKind.entries.size) { "${CombKind.entries.size} columns expected, got ${columns.size}" }
            return CombKind.entries.zip(columns.toList()).fold(NONE) { result, (kind, value) -> result.with(kind, value ?: 0) }
        }
    }
}

/** A stored or synced value: 0 becomes empty. */
fun Int.orNullIfZero(): Int? = takeIf { it != 0 }
