package de.oswaldpitscheider.hivedirector.core.model

import de.oswaldpitscheider.hivedirector.core.model.calculation.Round
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The round running on this device (WA-05, WA-06), shared by the round screen and the scanner. It lives only while
 * the app runs and is never stored or synced.
 */
class RoundSession {
    private val _round = MutableStateFlow<Round?>(null)
    val round: StateFlow<Round?> = _round.asStateFlow()

    fun start(round: Round) {
        _round.value = round
    }

    fun update(change: (Round) -> Round) = _round.update { it?.let(change) }

    fun end() {
        _round.value = null
    }
}
