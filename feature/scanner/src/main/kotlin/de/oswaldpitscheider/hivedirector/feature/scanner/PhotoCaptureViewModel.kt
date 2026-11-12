package de.oswaldpitscheider.hivedirector.feature.scanner

import androidx.lifecycle.ViewModel
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PhotoCaptureState(
    /** How many photos still fit into the inspection. */
    val remaining: Int,
    val taken: Int = 0,
    /** Counts the taps on the shutter; the camera takes one photo per step. */
    val shutter: Int = 0,
    val failed: Boolean = false,
) {
    val canShoot: Boolean get() = taken < remaining
}

/** PH-01: takes photos one after the other and hands each to the inspection through [CapturedPhotos]. */
@HiltViewModel(assistedFactory = PhotoCaptureViewModel.Factory::class)
class PhotoCaptureViewModel @AssistedInject constructor(
    @Assisted private val remaining: Int,
    private val captured: CapturedPhotos,
    private val log: ErrorLog,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(remaining: Int): PhotoCaptureViewModel
    }

    private val _state = MutableStateFlow(PhotoCaptureState(remaining))
    val state: StateFlow<PhotoCaptureState> = _state.asStateFlow()

    /** A tap on the shutter, unless the inspection is full. */
    fun shoot() = _state.update { if (it.canShoot) it.copy(shutter = it.shutter + 1) else it }

    /** The camera stored a photo at [uri]. */
    fun onSaved(uri: String) {
        captured.add(uri)
        _state.update { it.copy(taken = it.taken + 1) }
    }

    fun onError(error: Throwable) {
        log.error(ErrorArea.ATTACHMENTS, error)
        _state.update { it.copy(failed = true) }
    }

    fun failureShown() = _state.update { it.copy(failed = false) }
}
