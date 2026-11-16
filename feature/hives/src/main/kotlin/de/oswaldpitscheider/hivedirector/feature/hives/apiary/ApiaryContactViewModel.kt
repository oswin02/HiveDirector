package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ContactRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/** AC-07: the contact shown on the page of an apiary. */
data class ApiaryContactInfo(val id: UUID, val name: String, val phone: String)

/** AC-07: the contact of one apiary; AC-12: none when it was deleted, here or on another device. */
@HiltViewModel(assistedFactory = ApiaryContactViewModel.Factory::class)
class ApiaryContactViewModel @AssistedInject constructor(
    @Assisted apiaryId: UUID,
    apiaries: ApiaryRepository,
    contacts: ContactRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(apiaryId: UUID): ApiaryContactViewModel
    }

    val contact: StateFlow<ApiaryContactInfo?> = combine(apiaries.observe(apiaryId), contacts.observeAll()) { apiary, all ->
        val id = apiary?.contactId ?: return@combine null
        all.firstOrNull { it.contact.meta.id == id }?.contact?.let { ApiaryContactInfo(it.meta.id, it.name, it.phone) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
