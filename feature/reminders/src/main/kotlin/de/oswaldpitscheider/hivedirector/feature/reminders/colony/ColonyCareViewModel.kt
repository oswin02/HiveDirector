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
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiaryOnDate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID

/** One treatment of the colony with the calculated end of its withdrawal period (RM-12). */
/** [personName]: who treated, or null when not recorded (WA-02). */
data class TreatmentRow(
    val id: UUID,
    val date: LocalDate,
    val endDate: LocalDate?,
    val product: String,
    val withdrawalEnd: LocalDate,
    val personName: String? = null,
    /** WA-14: where the colony's hive stood on the start date; null when unknown. */
    val apiaryName: String? = null,
)

/** [personName]: the person in charge, or null for anyone (WA-03). */
data class ColonyTaskRow(val id: UUID, val title: String, val dueDate: LocalDate, val overdue: Boolean, val personName: String? = null)

data class ColonyCareState(
    val loading: Boolean = true,
    /** RM-13: the end of the active withdrawal period; null when none is active. */
    val withdrawalUntil: LocalDate? = null,
    /** Newest first. */
    val treatments: List<TreatmentRow> = emptyList(),
    /** HM-41: older treatments are left out; "Show all" opens the colony history. */
    val moreTreatments: Boolean = false,
    /** Open tasks of the colony, by due date. */
    val tasks: List<ColonyTaskRow> = emptyList(),
)

/** Treatments, the active withdrawal period and the open tasks of a colony, shown on its detail. */
@HiltViewModel(assistedFactory = ColonyCareViewModel.Factory::class)
class ColonyCareViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    treatments: TreatmentRepository,
    tasks: TaskRepository,
    persons: PersonRepository,
    colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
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
        tasks.observeOpen(),
        persons.observeAll(),
        ApiaryOnDate.observe(colonies.observePlacements(colonyId), hives.observeAllStays(), apiaries.observeAll()),
    ) { treatmentList, open, people, apiaryOn ->
        val names = people.associate { it.meta.id to it.name }
        // HM-41: running today or started this calendar year; the colony history has all of them.
        val recent = treatmentList.filter { (it.endDate ?: it.date) >= today || it.date.year == today.year }
        ColonyCareState(
            loading = false,
            withdrawalUntil = DueDateCalculator.withdrawalActiveUntil(treatmentList, today),
            moreTreatments = recent.size < treatmentList.size,
            treatments = recent.sortedByDescending { it.date }.map {
                TreatmentRow(
                    it.meta.id, it.date, it.endDate, it.product, DueDateCalculator.withdrawalEnd(it), it.personId?.let(names::get),
                    apiaryOn.of(colonyId, it.date),
                )
            },
            tasks = open.filter { it.colonyId == colonyId }.sortedBy { it.dueDate }.map {
                ColonyTaskRow(it.meta.id, it.title, it.dueDate, overdue = it.dueDate < today, personName = it.personId?.let(names::get))
            },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyCareState())
}
