package de.oswaldpitscheider.hivedirector.feature.reminders.subject

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.feature.reminders.colony.OpenTaskRow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class SubjectTasksState(
    val loading: Boolean = true,
    /** The open tasks of the subject, the earliest due first. */
    val tasks: List<OpenTaskRow> = emptyList(),
)

/** The open tasks of an apiary (WA-21) or a container, shown where the subject is. */
@HiltViewModel(assistedFactory = SubjectTasksViewModel.Factory::class)
class SubjectTasksViewModel @AssistedInject constructor(
    @Assisted private val subject: TaskSubject,
    tasks: TaskRepository,
    persons: PersonRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(subject: TaskSubject): SubjectTasksViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    // Eagerly: the list stays current while its screen is on the back stack, e.g. after a task was edited.
    val state: StateFlow<SubjectTasksState> = combine(tasks.observeOpen(), persons.observeAll()) { open, people ->
        val names = people.associate { it.meta.id to it.name }
        SubjectTasksState(
            loading = false,
            tasks = open.filter(subject::of).sortedBy { it.dueDate }.map {
                OpenTaskRow(it.meta.id, it.title, it.dueDate, overdue = it.dueDate < today, personName = it.personId?.let(names::get))
            },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SubjectTasksState())
}
