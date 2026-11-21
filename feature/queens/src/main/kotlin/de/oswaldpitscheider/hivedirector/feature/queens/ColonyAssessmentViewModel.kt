package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.BreedingAssessments
import de.oswaldpitscheider.hivedirector.core.model.calculation.WinterHardiness
import de.oswaldpitscheider.hivedirector.core.model.repository.BreedingAssessmentRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/** BT-06, BT-07: an assessment with its winter hardiness, which is null without both values. */
data class AssessmentRow(val assessment: BreedingAssessment, val hardiness: WinterHardiness?, val outWinteringOpen: Boolean = false)

/** [extended] is QN-17, BU-02: the breeding functions show only in the extended view; the records stay in view. */
data class ColonyAssessmentState(val loading: Boolean = true, val rows: List<AssessmentRow> = emptyList(), val extended: Boolean = true)

/** BT-06, BT-07: the yearly assessments of a colony, newest year first. */
@HiltViewModel(assistedFactory = ColonyAssessmentViewModel.Factory::class)
class ColonyAssessmentViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    assessments: BreedingAssessmentRepository,
    view: ViewMode,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyAssessmentViewModel
    }

    // Eagerly: the section stays current while a form is on top of the colony.
    private val thisYear = clock.now().atZone(zones.zone()).year

    val state: StateFlow<ColonyAssessmentState> = combine(assessments.observeAll(), view.extended) { list, open ->
        ColonyAssessmentState(loading = false, rows = list.filter { it.colonyId == colonyId }.map { it.toRow(thisYear) }, extended = open)
    }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ColonyAssessmentState())
}

/** BT-06: the out-wintering is open once the spring after the in-wintering has begun, that is from the year after [year]. */
internal fun BreedingAssessment.toRow(thisYear: Int) =
    AssessmentRow(this, BreedingAssessments.winterHardiness(winteringIn, winteringOut), outWinteringOpen = winteringIn != null && winteringOut == null && year < thisYear)
