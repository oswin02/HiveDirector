package de.oswaldpitscheider.hivedirector.core.model

/** A weight in whole grams. The UI shows kg. */
@JvmInline
value class Grams(val value: Int) {
    init {
        require(value >= 0) { "Grams must not be negative, was $value" }
    }
}
