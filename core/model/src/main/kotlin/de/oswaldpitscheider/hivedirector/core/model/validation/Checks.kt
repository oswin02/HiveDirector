package de.oswaldpitscheider.hivedirector.core.model.validation

/** Collects every failed check, then builds the result only if none failed. */
internal class Checks {
    private val errors = linkedSetOf<ValidationError>()

    fun check(condition: Boolean, error: ValidationError) {
        if (!condition) errors += error
    }

    /** Reports [error] when [value] is null. Read the value inside [thenBuild]. */
    fun <T : Any> required(value: T?, error: ValidationError): Checked<T> {
        check(value != null, error)
        return Checked(value)
    }

    /** Takes over the errors of a nested result. Read the value inside [thenBuild]. */
    fun <T : Any> accept(result: Validated<T>): Checked<T> = when (result) {
        is Validated.Valid -> Checked(result.value)
        is Validated.Invalid -> {
            errors += result.errors
            Checked(null)
        }
    }

    fun <T> thenBuild(build: () -> T): Validated<T> =
        if (errors.isEmpty()) Validated.Valid(build()) else Validated.Invalid(errors.toSet())
}

/** A value whose presence has been checked. It is only read in [Checks.thenBuild], after every check passed. */
internal class Checked<out T : Any>(private val raw: T?) {
    val value: T get() = checkNotNull(raw) { "Checked value read although its check failed" }
}

internal inline fun <T> validate(block: Checks.() -> Validated<T>): Validated<T> = Checks().block()

/** True when [value] is empty or within [range]. */
internal fun Int?.isEmptyOrIn(range: IntRange): Boolean = this == null || this in range
