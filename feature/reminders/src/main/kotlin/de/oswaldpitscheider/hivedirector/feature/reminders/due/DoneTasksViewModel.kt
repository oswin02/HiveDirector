package de.oswaldpitscheider.hivedirector.feature.reminders.due

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyApiaries
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class DoneTasksState(val loading: Boolean = true, val done: List<DoneEntry> = emptyList())

/** WA-16, WA-17: all done tasks, the most recently done first, tasks for several colonies of one apiary in one row. */
@HiltViewModel
class DoneTasksViewModel @Inject constructor(
    private val tasks: TaskRepository,
    colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
    containers: HarvestContainerRepository,
    zones: TimeZoneProvider,
) : ViewModel() {

    private val expanded = MutableStateFlow<Set<String>>(emptySet())

    private val apiaryOf = combine(colonies.observeOpenPlacements(), hives.observeAll()) { open, hiveList -> ColonyApiaries.of(open, hiveList) }

    val state: StateFlow<DoneTasksState> = combine(
        tasks.observeDone(),
        apiaryOf,
        apiaries.observeAll(),
        combine(colonies.observeDisplayNames(), containers.observeAll(), ::Pair),
        expanded,
    ) { done, colonyApiaries, apiaryList, (names, containerList), open ->
        val apiaryNames = apiaryList.associate { it.meta.id to it.name }
        val containerNames = containerList.associate { it.meta.id to it.name }
        DoneTasksState(loading = false, done = doneEntries(done, colonyApiaries, apiaryNames, names, containerNames, zones.zone(), open))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DoneTasksState())

    /** WA-17: shows or hides the tasks of a group. */
    fun toggle(key: String) = expanded.update { if (key in it) it - key else it + key }

    /** RM-21: marking a task open brings it back to the due overview. */
    fun setDone(taskIds: List<UUID>, done: Boolean) {
        viewModelScope.launch { taskIds.forEach { tasks.setDone(it, done) } }
    }
}
