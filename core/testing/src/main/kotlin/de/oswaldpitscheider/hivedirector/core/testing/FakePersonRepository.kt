package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.PersonInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory people with the validation of [PersonInput], in natural order (WA-01). */
class FakePersonRepository : PersonRepository {
    val persons = MutableStateFlow<List<Person>>(emptyList())

    override fun observeAll(): Flow<List<Person>> = persons.map { list -> list.sortedWith(compareBy(NaturalOrder) { it.name }) }

    override fun observeActive(): Flow<List<Person>> = observeAll().map { list -> list.filter { it.active } }

    override fun observe(id: UUID): Flow<Person?> = persons.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: PersonInput): WriteResult<Person> = save(input, testMeta())

    override suspend fun update(id: UUID, input: PersonInput): WriteResult<Person> {
        val existing = persons.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return save(input, existing.meta.copy(version = existing.meta.version + 1))
    }

    private fun save(input: PersonInput, meta: RecordMeta): WriteResult<Person> = when (val result = input.toEntity(meta)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            persons.value = persons.value.filterNot { it.meta.id == meta.id } + result.value
            WriteResult.Saved(result.value)
        }
    }
}

fun person(name: String, active: Boolean = true): Person = Person(testMeta(), name, active)
