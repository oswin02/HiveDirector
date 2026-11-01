package de.oswaldpitscheider.hivedirector.feature.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** SY-20: whether "More" and its sync entry show a dot. */
@HiltViewModel
class UnreadSyncNoticesViewModel @Inject constructor(settings: SettingsRepository) : ViewModel() {
    val unread: StateFlow<Boolean> = settings.syncNotices.map { it.unread }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
}
