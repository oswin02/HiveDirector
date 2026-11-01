package de.oswaldpitscheider.hivedirector.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** LF-01: honey colours until the beekeeper switches on the wallpaper colours in the settings. */
@HiltViewModel
class AppThemeViewModel @Inject constructor(settings: SettingsRepository) : ViewModel() {
    val wallpaperColours: StateFlow<Boolean> = settings.wallpaperColours.stateIn(viewModelScope, SharingStarted.Eagerly, false)
}
