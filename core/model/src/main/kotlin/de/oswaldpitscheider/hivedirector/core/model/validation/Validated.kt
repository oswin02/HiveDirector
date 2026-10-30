package de.oswaldpitscheider.hivedirector.core.model.validation

/** Result of validating user input. Expected failures are values, not exceptions. */
sealed interface Validated<out T> {
    data class Valid<out T>(val value: T) : Validated<T>

    /** All problems found, in a stable order. Never empty. */
    data class Invalid(val errors: Set<ValidationError>) : Validated<Nothing> {
        init {
            require(errors.isNotEmpty()) { "Invalid needs at least one error" }
        }
    }
}
