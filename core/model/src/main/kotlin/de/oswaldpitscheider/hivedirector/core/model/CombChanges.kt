package de.oswaldpitscheider.hivedirector.core.model

/** IN-14: the kinds of comb a hive card counts as given or taken, in the order of the form. */
enum class CombKind { COMBS, FOUNDATION, BROOD_COMBS, FOOD_COMBS }

/**
 * IN-14: the combs given (+) and taken (−) at an inspection, per kind, as on a hive card. 0 is none; a value of 0 is
 * stored as empty.
 */
data class CombChanges(
    val combs: Int = 0,
    val foundation: Int = 0,
    val broodCombs: Int = 0,
    val foodCombs: Int = 0,
) {
    operator fun get(kind: CombKind): Int = when (kind) {
        CombKind.COMBS -> combs
        CombKind.FOUNDATION -> foundation
        CombKind.BROOD_COMBS -> broodCombs
        CombKind.FOOD_COMBS -> foodCombs
    }

    fun with(kind: CombKind, value: Int): CombChanges = when (kind) {
        CombKind.COMBS -> copy(combs = value)
        CombKind.FOUNDATION -> copy(foundation = value)
        CombKind.BROOD_COMBS -> copy(broodCombs = value)
        CombKind.FOOD_COMBS -> copy(foodCombs = value)
    }

    /** IN-14: every kind from −30 to +30. */
    val inRange: Boolean get() = CombKind.entries.all { get(it) in RANGE }

    /** TP-12: the kinds still at 0 take the value of [other]. */
    fun filledFrom(other: CombChanges): CombChanges = CombKind.entries.fold(this) { result, kind -> if (get(kind) == 0) result.with(kind, other[kind]) else result }

    /** IN-15: the kinds other than 0 with their value, in the order of the form. */
    val entries: List<Pair<CombKind, Int>> get() = CombKind.entries.map { it to get(it) }.filter { it.second != 0 }

    val isEmpty: Boolean get() = this == NONE

    companion object {
        val NONE = CombChanges()

        /** IN-14 */
        val RANGE = -30..30

        /** IN-15: "+2", "−1" with the minus sign, "0". */
        fun signed(value: Int): String = when {
            value > 0 -> "+$value"
            value < 0 -> "\u2212${-value}"
            else -> "0"
        }

        /** The stored columns: null for 0. */
        fun of(combs: Int?, foundation: Int?, broodCombs: Int?, foodCombs: Int?) = CombChanges(combs ?: 0, foundation ?: 0, broodCombs ?: 0, foodCombs ?: 0)
    }
}

/** A stored or synced value: 0 becomes empty. */
fun Int.orNullIfZero(): Int? = takeIf { it != 0 }
