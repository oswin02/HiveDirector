package de.oswaldpitscheider.hivedirector.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * QR-45: the container picked by scanning its label, handed from the scanner to the batch form that opened it. It lives
 * only while the app runs and is never stored or synced.
 */
class PickedContainer {
    private val _container = MutableStateFlow<UUID?>(null)
    val container: StateFlow<UUID?> = _container.asStateFlow()

    fun pick(id: UUID) {
        _container.value = id
    }

    /** Called by the form once it took the container, and when a form opens, so an old pick is not taken. */
    fun clear() {
        _container.value = null
    }
}
