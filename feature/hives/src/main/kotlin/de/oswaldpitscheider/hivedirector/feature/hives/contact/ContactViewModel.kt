package de.oswaldpitscheider.hivedirector.feature.hives.contact

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** An apiary on the page of its contact. */
data class ContactApiary(val id: UUID, val name: String)

/** AC-10: the question before deleting, with the number of apiaries that lose their contact. */
data class ContactDeletion(val apiaries: Int)

data class ContactState(
    val loading: Boolean = true,
    val contact: Contact? = null,
    val apiaries: List<ContactApiary> = emptyList(),
    val confirmingDelete: ContactDeletion? = null,
    /** The contact is gone: deleted here or on another device. */
    val closed: Boolean = false,
)

/** AC-03: the page of a contact with its apiaries; AC-10: deleting it keeps the apiaries. */
@HiltViewModel(assistedFactory = ContactViewModel.Factory::class)
class ContactViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val contacts: ContactRepository,
    apiaries: ApiaryRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): ContactViewModel
    }

    private val deletion = MutableStateFlow<ContactDeletion?>(null)

    val state: StateFlow<ContactState> = combine(contacts.observe(id), apiaries.observeAll(), deletion) { contact, all, deleting ->
        ContactState(
            loading = false,
            contact = contact,
            apiaries = all.filter { it.contactId == id }.sortedBy { it.name.lowercase() }.map { ContactApiary(it.meta.id, it.name) },
            confirmingDelete = deleting,
            closed = contact == null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ContactState())

    fun requestDelete() = deletion.update { ContactDeletion(state.value.apiaries.size) }

    fun dismissDelete() = deletion.update { null }

    fun confirmDelete() {
        viewModelScope.launch {
            contacts.delete(id)
            deletion.update { null }
        }
    }
}
