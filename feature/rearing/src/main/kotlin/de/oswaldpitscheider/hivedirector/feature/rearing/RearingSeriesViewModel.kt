package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingSchedule
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** RS-04: one task of the series; [colony] is the one it is about now. */
data class SeriesTask(val id: UUID, val title: String, val date: LocalDate, val done: Boolean, val colony: SeriesColony?)

data class SeriesPage(
    val series: SeriesSummary,
    /** RS-04: days since grafting, negative before it. */
    val day: Long,
    val notes: String?,
    val tasks: List<SeriesTask>,
    /** RS-10. */
    val hints: List<SeriesHint>,
)

data class RearingSeriesState(
    val loading: Boolean = true,
    val page: SeriesPage? = null,
    val today: LocalDate,
    /** RS-08: the date of the confirmation that is shown, or null. */
    val cancelling: LocalDate? = null,
    /** The series no longer exists. */
    val closed: Boolean = false,
)

/** RS-04, RS-08: the page of a rearing series. */
@HiltViewModel(assistedFactory = RearingSeriesViewModel.Factory::class)
class RearingSeriesViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val rearing: RearingRepository,
    queens: QueenRepository,
    colonies: ColonyRepository,
    treatments: TreatmentRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): RearingSeriesViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()
    private val cancelling = MutableStateFlow<LocalDate?>(null)

    val state: StateFlow<RearingSeriesState> = combine(
        rearing.observeSeries(id), rearing.observeTasks(id), references(queens, colonies), treatments.observeAll(), cancelling,
    ) { series, tasks, references, treatments, cancelling ->
        val page = series?.let {
            SeriesPage(
                series = references.summary(it),
                day = RearingSchedule.daysSinceGrafting(it.graftDate, today),
                notes = it.notes,
                tasks = tasks.map { task -> SeriesTask(task.meta.id, task.title, task.dueDate, task.doneAt != null, task.colonyId?.let(references::colony)) },
                hints = references.hints(it.graftDate, it.steps, it.starterColonyId, it.finisherColonyId, treatments),
            )
        }
        RearingSeriesState(loading = false, page = page, today = today, cancelling = cancelling, closed = series == null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RearingSeriesState(today = today))

    fun requestCancel() {
        cancelling.value = today
    }

    fun pickCancelDate(date: LocalDate) {
        cancelling.value = date
    }

    fun dismissCancel() {
        cancelling.value = null
    }

    fun confirmCancel() {
        val date = cancelling.value ?: return
        cancelling.value = null
        // The date field offers no later day, so a rejection cannot come from the screen.
        viewModelScope.launch { rearing.cancel(id, date) }
    }
}
