package de.oswaldpitscheider.hivedirector.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * GD-16: "Delete downloaded weather data" deletes the cache of daily means and the list of stations after a
 * confirmation. The chosen stations are a setting and stay.
 */
@HiltViewModel
class WeatherDataViewModel @Inject constructor(private val downloader: WeatherDownloader) : ViewModel() {
    private val _confirming = MutableStateFlow(false)
    val confirming: StateFlow<Boolean> = _confirming.asStateFlow()

    private val _deleted = MutableStateFlow(false)

    /** The data were deleted just now; the screen says so once. */
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    fun ask() {
        _confirming.value = true
    }

    fun cancel() {
        _confirming.value = false
    }

    fun confirm() {
        _confirming.value = false
        viewModelScope.launch {
            downloader.deleteAll()
            _deleted.value = true
        }
    }

    fun deletedShown() {
        _deleted.value = false
    }
}
