package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactSummary
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ContactInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

/** In-memory contacts with the validation of [ContactInput]; the apiary counts come from [apiaries]. */
class FakeContactRepository(private val apiaries: StateFlow<List<Apiary>?> = MutableStateFlow(emptyList())) : ContactRepository {
    val contacts = MutableStateFlow<List<Contact>>(emptyList())
    val deleted = mutableListOf<UUID>()

    override fun observeAll(): Flow<List<ContactSummary>> = combine(contacts, apiaries) { list, apiaries ->
        list.sortedBy { it.name.lowercase() }.map { contact -> ContactSummary(contact, apiaries.orEmpty().count { it.contactId == contact.meta.id }) }
    }

    override fun observe(id: UUID): Flow<Contact?> = contacts.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: ContactInput): WriteResult<Contact> = when (val result = input.toEntity(testMeta())) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            contacts.value = contacts.value + result.value
            WriteResult.Saved(result.value)
        }
    }

    override suspend fun update(id: UUID, input: ContactInput): WriteResult<Contact> {
        val existing = contacts.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE))) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                contacts.value = contacts.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (contacts.value.none { it.meta.id == id }) return WriteResult.NotFound
        contacts.value = contacts.value.filterNot { it.meta.id == id }
        deleted += id
        return WriteResult.Saved(Unit)
    }
}
