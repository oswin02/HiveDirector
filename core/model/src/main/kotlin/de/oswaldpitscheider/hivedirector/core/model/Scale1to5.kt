package de.oswaldpitscheider.hivedirector.core.model

/** A rating from 1 (very weak or very low) to 5 (very strong or plenty). "Not assessed" is null, not a value. */
@JvmInline
value class Scale1to5(val value: Int) {
    init {
        require(value in RANGE) { "Scale value must be in $RANGE, was $value" }
    }

    companion object {
        val RANGE = 1..5
    }
}
