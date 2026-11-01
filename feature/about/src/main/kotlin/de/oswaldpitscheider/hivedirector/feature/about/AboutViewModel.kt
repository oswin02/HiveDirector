package de.oswaldpitscheider.hivedirector.feature.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AboutState(
    val loading: Boolean = true,
    val versionName: String = "",
    val licenseText: String = "",
    val libraries: List<ThirdPartyLibrary> = emptyList(),
)

/** AB-02–AB-04: version, license and libraries, read once; the library list is parsed off the main thread. */
@HiltViewModel
class AboutViewModel @Inject constructor(source: AboutSource) : ViewModel() {
    val state: StateFlow<AboutState> = flow {
        emit(
            AboutState(
                loading = false,
                versionName = source.versionName(),
                licenseText = source.licenseText(),
                libraries = source.libraries().sortedBy { it.name.lowercase() },
            ),
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, AboutState())
}
