package de.oswaldpitscheider.hivedirector.feature.hives.contact

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID
import javax.inject.Inject

/** AC-02: one row of the contact list. */
data class ContactRow(val id: UUID, val name: String, val phone: String, val apiaries: Int)

data class ContactsState(val loading: Boolean = true, val query: String = "", val rows: List<ContactRow> = emptyList(), val any: Boolean = false)

/** AC-02: the contacts by name with their number and apiaries, searched by name, number and notes. */
@HiltViewModel
class ContactsViewModel @Inject constructor(contacts: ContactRepository) : ViewModel() {
    private val query = MutableStateFlow("")

    val state: StateFlow<ContactsState> = combine(contacts.observeAll(), query) { list, q ->
        ContactsState(
            loading = false,
            query = q,
            rows = list.filter { it.contact.matches(q) }.map { ContactRow(it.contact.meta.id, it.contact.name, it.contact.phone, it.apiaryCount) },
            any = list.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ContactsState())

    fun search(text: String) {
        query.value = text
    }
}
