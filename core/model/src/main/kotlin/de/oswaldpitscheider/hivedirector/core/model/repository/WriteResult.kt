package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError

/** Outcome of a repository write. Expected failures are values, not exceptions. */
sealed interface WriteResult<out T> {
    data class Saved<out T>(val value: T) : WriteResult<T>

    /** Invalid input or a broken rule. Never empty. */
    data class Rejected(val errors: Set<ValidationError>) : WriteResult<Nothing> {
        init {
            require(errors.isNotEmpty()) { "Rejected needs at least one error" }
        }
    }

    /** No live record with the given id. */
    data object NotFound : WriteResult<Nothing>
}
