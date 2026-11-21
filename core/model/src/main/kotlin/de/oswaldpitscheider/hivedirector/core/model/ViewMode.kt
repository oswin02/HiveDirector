package de.oswaldpitscheider.hivedirector.core.model

import kotlinx.coroutines.flow.Flow

/**
 * The view of this device (BU-02, BU-17, [ADR 0083](docs/07-decisions/0083-simplified-and-extended-view.md)): the
 * simplified view shows the beekeeping, the extended view adds the business area and the breeding functions (QN-17).
 * Switching only hides or shows; records stay and keep syncing. The bees are part of both views (BU-03).
 */
interface ViewMode {
    /** Whether this device shows the extended view. */
    val extended: Flow<Boolean>

    suspend fun setExtended(on: Boolean)
}
