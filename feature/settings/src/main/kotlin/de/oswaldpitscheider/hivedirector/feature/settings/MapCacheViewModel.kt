package de.oswaldpitscheider.hivedirector.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.map.MapCache
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What deleting the map cache led to. */
sealed interface MapCacheMessage {
    data class Freed(val bytes: Long) : MapCacheMessage

    data object Failed : MapCacheMessage
}

/** AM-09: "Delete map cache" empties the tile cache of this device; nothing else is affected, so it asks nothing. */
@HiltViewModel
class MapCacheViewModel @Inject constructor(private val cache: MapCache) : ViewModel() {
    private val _message = MutableStateFlow<MapCacheMessage?>(null)

    /** Said once by the screen. */
    val message: StateFlow<MapCacheMessage?> = _message.asStateFlow()

    fun delete() {
        viewModelScope.launch { _message.value = cache.clear()?.let(MapCacheMessage::Freed) ?: MapCacheMessage.Failed }
    }

    fun messageShown() {
        _message.value = null
    }
}
