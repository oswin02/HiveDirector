package de.oswaldpitscheider.hivedirector.core.data.repository

import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError

/** Adds the errors of rules that need the database to the input validation, so all problems are reported together. */
internal inline fun <T> Validated<T>.withRules(rules: MutableSet<ValidationError>.() -> Unit): Validated<T> {
    val errors = linkedSetOf<ValidationError>()
    if (this is Validated.Invalid) errors += this.errors
    errors.rules()
    return if (errors.isEmpty()) this else Validated.Invalid(errors)
}

/** Writes a valid record and reports it as saved, or reports the rejection without writing. */
internal inline fun <T> Validated<T>.saveWith(write: (T) -> Unit): WriteResult<T> = when (this) {
    is Validated.Invalid -> WriteResult.Rejected(errors)
    is Validated.Valid -> {
        write(value)
        WriteResult.Saved(value)
    }
}

/** A valid record with fields the input does not carry taken over from the stored one, e.g. the series of a task (RS-09). */
internal inline fun <T> Validated<T>.keeping(stored: (T) -> T): Validated<T> = when (this) {
    is Validated.Invalid -> this
    is Validated.Valid -> Validated.Valid(stored(value))
}
