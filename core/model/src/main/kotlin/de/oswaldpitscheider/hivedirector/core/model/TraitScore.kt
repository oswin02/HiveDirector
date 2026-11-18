package de.oswaldpitscheider.hivedirector.core.model

/**
 * BT-01: a score of a breeding trait, 1 to 4 in steps of 0.5; 4 is the best. Stored as the number of half points
 * (2 to 8), so nothing is saved or compared as a fraction. "Not assessed" is null, not a value.
 */
@JvmInline
value class TraitScore(val halves: Int) {
    init {
        require(halves in HALVES) { "Trait score must be 2 to 8 half points, was $halves" }
    }

    /** The score as a number, 1.0 to 4.0. */
    val points: Double get() = halves / 2.0

    companion object {
        val HALVES = 2..8
    }
}
