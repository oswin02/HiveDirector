package de.oswaldpitscheider.hivedirector.feature.hives

import de.oswaldpitscheider.hivedirector.core.model.PositionProvider
import de.oswaldpitscheider.hivedirector.core.model.PositionResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred

/** Gives [result] once [gate] is opened; without a gate at once. Counts the searches and the cancelled ones. */
class FakePositionProvider : PositionProvider {
    var result: PositionResult = PositionResult.Found(46.7152, 11.6562, precise = true)
    var gate: CompletableDeferred<Unit>? = null
    var searches = 0
        private set
    var cancelled = 0
        private set

    override suspend fun current(): PositionResult {
        searches++
        try {
            gate?.await()
        } catch (e: CancellationException) {
            cancelled++
            throw e
        }
        return result
    }
}
