package de.oswaldpitscheider.hivedirector.core.model.validation

/** Collects every failed check, then builds the result only if none failed. */
internal class Checks {
    private val errors = linkedSetOf<ValidationError>()

    fun check(condition: Boolean, error: ValidationError) {
        if (!condition) errors += error
    }

    fun <T> thenBuild(build: () -> T): Validated<T> =
        if (errors.isEmpty()) Validated.Valid(build()) else Validated.Invalid(errors.toSet())
}

internal inline fun <T> validate(block: Checks.() -> Validated<T>): Validated<T> = Checks().block()

/** True when [value] is empty or within [range]. */
internal fun Int?.isEmptyOrIn(range: IntRange): Boolean = this == null || this in range
