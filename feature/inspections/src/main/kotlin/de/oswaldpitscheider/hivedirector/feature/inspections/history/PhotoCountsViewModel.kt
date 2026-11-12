package de.oswaldpitscheider.hivedirector.feature.inspections.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.util.UUID
import javax.inject.Inject

/** PH-05: how many photos each inspection has, for the rows of the colony history. */
@HiltViewModel
class PhotoCountsViewModel @Inject constructor(photos: AttachmentRepository) : ViewModel() {
    val counts: StateFlow<Map<UUID, Int>> = photos.observePhotoCounts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
}
