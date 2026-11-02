package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta

/** Raw form values of a [Person] (WA-01). */
data class PersonInput(
    val name: String? = null,
    val active: Boolean = true,
) {
    fun toEntity(meta: RecordMeta): Validated<Person> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@PersonInput.name)?.length ?: 0) <= Person.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        thenBuild { Person(meta = meta, name = name.value, active = active) }
    }
}
