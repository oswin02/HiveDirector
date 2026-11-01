package de.oswaldpitscheider.hivedirector.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ThemeMode
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** LF-01, LF-09: the colours and the light or dark theme the beekeeper chose in the settings. */
@HiltViewModel
class AppThemeViewModel @Inject constructor(settings: SettingsRepository) : ViewModel() {
    val wallpaperColours: StateFlow<Boolean> = settings.wallpaperColours.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** LF-09: light, dark or like the system. */
    val themeMode: StateFlow<ThemeMode> = settings.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)
}
