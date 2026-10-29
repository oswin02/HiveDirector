package de.oswaldpitscheider.hivedirector.core.model

/**
 * An enum stored by a stable code. Codes are never renamed or removed; new codes may be added.
 * See docs/03-domain/data-model.md ("Value Conventions").
 */
interface StableCode {
    val code: String
}

/** The entry of [E] with the given [code], or null if the code is unknown. */
inline fun <reified E> stableCodeOf(code: String): E? where E : Enum<E>, E : StableCode =
    enumValues<E>().firstOrNull { it.code == code }
