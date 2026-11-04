package de.oswaldpitscheider.hivedirector.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * HM-40: the hive picked by scanning, handed from the scanner to the hive picker that opened it. It lives only while
 * the app runs and is never stored or synced.
 */
class PickedHive {
    private val _hive = MutableStateFlow<UUID?>(null)
    val hive: StateFlow<UUID?> = _hive.asStateFlow()

    fun pick(id: UUID) {
        _hive.value = id
    }

    /** Called by the picker once it took the hive, and when a picker opens, so an old pick is not taken. */
    fun clear() {
        _hive.value = null
    }
}
