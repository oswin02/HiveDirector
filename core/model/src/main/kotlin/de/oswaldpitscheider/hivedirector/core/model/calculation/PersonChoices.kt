package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Person
import java.util.UUID

/** The people offered in a form (WA-01, WA-02). */
object PersonChoices {
    /** Active people in the given order, and [selected] even when inactive, so a record keeps its person. */
    fun of(persons: List<Person>, selected: UUID?): List<Person> = persons.filter { it.active || it.meta.id == selected }

    /** The choices of a person field: null ("nobody") first, then [of] as id to name. */
    fun options(persons: List<Person>, selected: UUID?): List<Pair<UUID?, String>> =
        listOf<Pair<UUID?, String>>(null to "") + of(persons, selected).map { it.meta.id to it.name }
}
