package de.oswaldpitscheider.hivedirector.feature.hives.colony

import java.util.UUID

/**
 * HM-46: the list a colony detail was opened from, as it was when the colony was tapped: the apiary the list is limited
 * to (null for all), and whether it also showed dead, merged, sold and absconded colonies. The search text is not part of it.
 */
data class ColonyScope(val apiaryId: UUID?, val includeInactive: Boolean) {
    companion object {
        /** The colonies still open today are swiped as the active ones, so that an inspection does not remove a page. */
        fun of(filter: ColonyFilter, apiaryId: UUID?) = ColonyScope(apiaryId, includeInactive = filter == ColonyFilter.ALL)
    }
}
