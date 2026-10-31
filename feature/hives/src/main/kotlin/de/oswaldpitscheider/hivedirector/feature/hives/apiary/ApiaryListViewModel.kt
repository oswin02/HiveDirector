package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.core.ui.state.toScreenState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ApiaryListViewModel @Inject constructor(repository: ApiaryRepository) : ViewModel() {
    val state: StateFlow<ScreenState<List<Apiary>>> = repository.observeAll()
        .map { it.toScreenState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ScreenState.Loading)
}

/** Keeps flows alive across a rotation. */
internal const val STOP_TIMEOUT_MS = 5_000L
