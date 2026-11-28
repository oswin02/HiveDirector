package de.oswaldpitscheider.hivedirector.core.model

/** What taking the phone's position led to (AL-01 to AL-03). */
sealed interface PositionResult {
    /** [precise] is false when only the approximate location is allowed, which may be off by some kilometres (AL-02). */
    data class Found(val latitude: Double, val longitude: Double, val precise: Boolean) : PositionResult

    /** Neither the precise nor the approximate location is allowed (AL-02). */
    data object NoPermission : PositionResult

    /** The phone's location is switched off (AL-03). */
    data object LocationOff : PositionResult

    /** No position within [PositionProvider.TIMEOUT_MILLIS] (AL-03). */
    data object TimedOut : PositionResult
}

/** The phone's position, taken once on the beekeeper's tap and never in the background (AL-01). */
interface PositionProvider {
    /** Searches until a position is found or [TIMEOUT_MILLIS] have passed; cancelling the coroutine stops the search (AL-03). */
    suspend fun current(): PositionResult

    /** AM-01: the last position the phone knows, only with the permission already granted; never searches or asks. */
    fun lastKnown(): PositionResult.Found? = null

    companion object {
        const val TIMEOUT_MILLIS = 30_000L
    }
}
