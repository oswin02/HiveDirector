package de.oswaldpitscheider.hivedirector.core.model.validation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.fail
import java.time.LocalDate

val TODAY: LocalDate = LocalDate.of(2026, 5, 10)

fun <T> Validated<T>.valid(): T = when (this) {
    is Validated.Valid -> value
    is Validated.Invalid -> fail("Expected valid, got $errors")
}

fun Validated<*>.assertRejectedWith(error: ValidationError) {
    when (this) {
        is Validated.Valid -> fail("Expected $error, got valid $value")
        is Validated.Invalid -> assertTrue(error in errors, "Expected $error in $errors")
    }
}

fun Validated<*>.assertRejectedWithExactly(vararg expected: ValidationError) {
    when (this) {
        is Validated.Valid -> fail("Expected ${expected.toList()}, got valid $value")
        is Validated.Invalid -> assertEquals(expected.toSet(), errors)
    }
}
