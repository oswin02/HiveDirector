package de.oswaldpitscheider.hivedirector.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * PH-01: the photos taken with the camera in the app, handed from the camera screen to the inspection that opened it.
 * The addresses live only while the app runs and are never stored or synced.
 */
class CapturedPhotos {
    private val _photos = MutableStateFlow<List<String>>(emptyList())
    val photos: StateFlow<List<String>> = _photos.asStateFlow()

    fun add(uri: String) {
        _photos.value = _photos.value + uri
    }

    /** The inspection takes what was captured; the list is empty again. */
    fun take(): List<String> = _photos.value.also { _photos.value = emptyList() }

    /** Called when an inspection opens, so photos of an abandoned capture are not taken. */
    fun clear() {
        _photos.value = emptyList()
    }
}
