package de.oswaldpitscheider.hivedirector.feature.reminders.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.DueDateCalculator
import de.oswaldpitscheider.hivedirector.core.model.repository.ReminderRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID

/** One treatment of the colony with the calculated end of its withdrawal period (RM-12). */
data class TreatmentRow(val id: UUID, val date: LocalDate, val endDate: LocalDate?, val product: String, val withdrawalEnd: LocalDate)

data class ColonyReminderRow(val id: UUID, val title: String, val dueDate: LocalDate, val overdue: Boolean)

data class ColonyCareState(
    val loading: Boolean = true,
    /** RM-13: the end of the active withdrawal period; null when none is active. */
    val withdrawalUntil: LocalDate? = null,
    /** Newest first. */
    val treatments: List<TreatmentRow> = emptyList(),
    /** Open reminders of the colony, by due date. */
    val reminders: List<ColonyReminderRow> = emptyList(),
)

/** Treatments, the active withdrawal period and the open reminders of a colony, shown on its detail. */
@HiltViewModel(assistedFactory = ColonyCareViewModel.Factory::class)
class ColonyCareViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    treatments: TreatmentRepository,
    reminders: ReminderRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyCareViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    // Eagerly: the section stays current while the colony detail is on the back stack, e.g. after an edit.
    val state: StateFlow<ColonyCareState> = combine(
        treatments.observeOfColony(colonyId),
        reminders.observeOpen(),
    ) { treatmentList, open ->
        ColonyCareState(
            loading = false,
            withdrawalUntil = DueDateCalculator.withdrawalActiveUntil(treatmentList, today),
            treatments = treatmentList.sortedByDescending { it.date }.map {
                TreatmentRow(it.meta.id, it.date, it.endDate, it.product, DueDateCalculator.withdrawalEnd(it))
            },
            reminders = open.filter { it.colonyId == colonyId }.sortedBy { it.dueDate }.map {
                ColonyReminderRow(it.meta.id, it.title, it.dueDate, overdue = it.dueDate < today)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyCareState())
}
