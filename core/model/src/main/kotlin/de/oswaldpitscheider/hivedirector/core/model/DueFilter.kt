package de.oswaldpitscheider.hivedirector.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * LO-10, CA-14: the apiary the due overview and the calendar are limited to. Both read this one choice, so what is chosen in
 * one holds in the other; it is not stored and starts on "all apiaries" with the app.
 */
class DueFilter {
    private val _apiaryId = MutableStateFlow<UUID?>(null)
    val apiaryId: StateFlow<UUID?> = _apiaryId.asStateFlow()

    /** Null shows all apiaries. */
    fun setApiary(apiaryId: UUID?) {
        _apiaryId.value = apiaryId
    }
}
