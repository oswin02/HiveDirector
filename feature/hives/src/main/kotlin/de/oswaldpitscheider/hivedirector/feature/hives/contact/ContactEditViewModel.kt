package de.oswaldpitscheider.hivedirector.feature.hives.contact

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ContactEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: ContactForm = ContactForm(),
    val errors: Map<ContactField, ValidationError> = emptyMap(),
    /** AC-04: the warning about another contact with the same number; the next "Save" saves anyway. */
    val warning: DuplicateWarning = DuplicateWarning(),
    val closed: Boolean = false,
) {
    val duplicateOf: String? get() = warning.duplicateOf
}

/** AC-01, AC-04, AC-09: creates a contact when [id] is null, otherwise changes it. */
@HiltViewModel(assistedFactory = ContactEditViewModel.Factory::class)
class ContactEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val contacts: ContactRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): ContactEditViewModel
    }

    private val _state = MutableStateFlow(ContactEditState(isNew = id == null, loading = id != null))
    val state: StateFlow<ContactEditState> = _state.asStateFlow()

    init {
        if (id != null) {
            viewModelScope.launch {
                val contact = contacts.observe(id).first()
                _state.update { if (contact == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = contact.toForm()) }
            }
        }
    }

    fun update(form: ContactForm) = _state.update { it.copy(form = form, warning = it.warning.afterEdit(form.phone)) }

    /** AC-09: the form is filled; the beekeeper checks it and saves. */
    fun takeFromPhone(picked: PhoneContact) = update(_state.value.form.withPhoneContact(picked))

    fun save() {
        val form = _state.value.form
        viewModelScope.launch {
            val warning = _state.value.warning.check(form, contacts.observeAll().first().map { it.contact }, except = id)
            if (warning != null) {
                _state.update { it.copy(errors = form.errors(), warning = warning) }
                return@launch
            }
            val result = if (id == null) contacts.create(form.toInput()) else contacts.update(id, form.toInput())
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }
}
