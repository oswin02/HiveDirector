package de.oswaldpitscheider.hivedirector.feature.settings.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.PersonInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class PersonRow(val id: UUID, val name: String, val active: Boolean, val isMe: Boolean)

/** The dialog for adding ([id] null) or editing a person. */
data class PersonForm(
    val id: UUID? = null,
    val name: String = "",
    val active: Boolean = true,
    /** WA-02: "This is me" on this device. */
    val isMe: Boolean = false,
    val error: ValidationError? = null,
)

data class PeopleState(
    val loading: Boolean = true,
    val people: List<PersonRow> = emptyList(),
    val form: PersonForm? = null,
)

/** People of the operation (WA-01) and the person using this device (WA-02). */
@HiltViewModel
class PeopleViewModel @Inject constructor(
    private val persons: PersonRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val form = MutableStateFlow<PersonForm?>(null)

    val state: StateFlow<PeopleState> = combine(persons.observeAll(), settings.myPerson, form) { list, me, form ->
        PeopleState(loading = false, people = list.map { PersonRow(it.meta.id, it.name, it.active, it.meta.id == me) }, form = form)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PeopleState())

    fun startAdd() {
        form.value = PersonForm()
    }

    fun startEdit(id: UUID) {
        val row = state.value.people.find { it.id == id } ?: return
        form.value = PersonForm(id = row.id, name = row.name, active = row.active, isMe = row.isMe)
    }

    fun edit(change: (PersonForm) -> PersonForm) = form.update { it?.let(change)?.copy(error = null) }

    fun cancel() {
        form.value = null
    }

    fun save() {
        val current = form.value ?: return
        val input = PersonInput(current.name, current.active)
        viewModelScope.launch {
            val result = if (current.id == null) persons.create(input) else persons.update(current.id, input)
            when (result) {
                is WriteResult.Saved -> {
                    val id = result.value.meta.id
                    val me = state.value.people.find { it.isMe }?.id
                    if (current.isMe) settings.setMyPerson(id) else if (me == id) settings.setMyPerson(null)
                    form.value = null
                }
                is WriteResult.Rejected -> form.update { it?.copy(error = result.errors.first()) }
                WriteResult.NotFound -> form.value = null
            }
        }
    }
}
