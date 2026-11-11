package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** QR-55, QR-56: whether the beekeeper agreed to the data of Google's scanning library; null while the answer is read. */
@HiltViewModel
class ScannerConsentViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    val agreed: StateFlow<Boolean?> = settings.scannerConsent
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun agree() {
        viewModelScope.launch { settings.setScannerConsent(true) }
    }
}
