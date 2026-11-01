package de.oswaldpitscheider.hivedirector.core.model.sync

import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

/** When local changes start a sync (SY-04). */
object SyncTrigger {
    const val DELAY_MS = 5_000L

    /**
     * One sync [DELAY_MS] after the last change, while something is still unsynced.
     * [unsynced] counts the records whose `version` differs from their `syncedVersion`.
     */
    @OptIn(FlowPreview::class)
    fun afterLocalChanges(unsynced: Flow<Int>): Flow<Unit> =
        unsynced.debounce(DELAY_MS).filter { it > 0 }.map { }
}
