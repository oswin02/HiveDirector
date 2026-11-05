package de.oswaldpitscheider.hivedirector.core.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * WA-08, WA-19: the colonies selected at one apiary, or in the list of all colonies (no apiary), for a treatment or a
 * task, shared by the colony list and the scanner.
 * It lives only while the app runs and is never stored or synced.
 */
class ColonySelection {
    /** [apiaryId] is null for a selection in the list of all colonies. */
    data class Selected(val apiaryId: UUID?, val colonyIds: List<UUID>)

    private val _selected = MutableStateFlow<Selected?>(null)
    val selected: StateFlow<Selected?> = _selected.asStateFlow()

    /** The colonies selected at [apiaryId], or in the list of all colonies for null; a selection elsewhere does not count. */
    fun at(apiaryId: UUID?): List<UUID> = _selected.value?.takeIf { it.apiaryId == apiaryId }?.colonyIds.orEmpty()

    fun toggle(apiaryId: UUID?, colonyId: UUID) = change(apiaryId) { if (colonyId in it) it - colonyId else it + colonyId }

    /** Adds [colonyIds] in their order; returns false when all of them were selected already. */
    fun add(apiaryId: UUID?, colonyIds: List<UUID>): Boolean {
        val before = at(apiaryId)
        change(apiaryId) { (it + colonyIds).distinct() }
        return at(apiaryId).size > before.size
    }

    fun clear() {
        _selected.value = null
    }

    private fun change(apiaryId: UUID?, block: (List<UUID>) -> List<UUID>) = _selected.update { current ->
        val ids = block(current?.takeIf { it.apiaryId == apiaryId }?.colonyIds.orEmpty())
        if (ids.isEmpty()) null else Selected(apiaryId, ids)
    }
}
