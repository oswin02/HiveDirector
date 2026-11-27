package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** LO-18: the apiaries swipe, but not while colonies are selected (WA-08). */
@HiltViewModel
class ApiaryPagerViewModel @Inject constructor(selection: ColonySelection) : ViewModel() {
    val swipes: StateFlow<Boolean> = selection.selected.map { it == null }.stateIn(viewModelScope, SharingStarted.Eagerly, selection.selected.value == null)
}
