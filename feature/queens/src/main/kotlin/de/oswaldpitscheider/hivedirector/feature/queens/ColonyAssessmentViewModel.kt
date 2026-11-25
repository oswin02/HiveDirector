package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.BreedingAssessments
import de.oswaldpitscheider.hivedirector.core.model.calculation.WinterHardiness
import de.oswaldpitscheider.hivedirector.core.model.repository.BreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/** BT-06, BT-07: an assessment with its winter hardiness, which is null without both values. */
data class AssessmentRow(val assessment: BreedingAssessment, val hardiness: WinterHardiness?, val outWinteringOpen: Boolean = false)

/** [extended] is QN-17, BU-02: the breeding functions show only in the extended view; the records stay in view. */
data class ColonyAssessmentState(
    val loading: Boolean = true,
    val rows: List<AssessmentRow> = emptyList(),
    /** BT-12: why the colony is excluded from breeding, or null. */
    val exclusion: BreedingExclusion? = null,
    val extended: Boolean = true,
    val thisYear: Int = 0,
    /** BT-06: the year the way out-wintering is for: the latest with an open out-wintering, otherwise last year. */
    val outWinteringYear: Int = 0,
)

/** BT-06, BT-07: the yearly assessments of a colony, newest year first; BT-12: its exclusion from breeding. */
@HiltViewModel(assistedFactory = ColonyAssessmentViewModel.Factory::class)
class ColonyAssessmentViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    assessments: BreedingAssessmentRepository,
    private val colonies: ColonyRepository,
    private val view: ViewMode,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyAssessmentViewModel
    }

    // Eagerly: the section stays current while a form is on top of the colony.
    private val thisYear = clock.now().atZone(zones.zone()).year

    val state: StateFlow<ColonyAssessmentState> = combine(assessments.observeAll(), colonies.observe(colonyId), view.extended) { list, colony, open ->
        val rows = list.filter { it.colonyId == colonyId }.map { it.toRow(thisYear) }
        ColonyAssessmentState(
            loading = false,
            rows = rows,
            exclusion = colony?.breedingExclusion,
            extended = open,
            thisYear = thisYear,
            outWinteringYear = rows.filter { it.outWinteringOpen }.maxOfOrNull { it.assessment.year } ?: (thisYear - 1),
        )
    }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ColonyAssessmentState())

    /** BT-12: marks the colony as excluded from breeding, or removes the mark with null; not in the simplified view (QN-17). */
    fun setExclusion(exclusion: BreedingExclusion?) {
        viewModelScope.launch { if (view.extended.first()) colonies.setBreedingExclusion(colonyId, exclusion) }
    }
}

/** BT-06: the out-wintering is open once the spring after the in-wintering has begun, that is from the year after [year]. */
internal fun BreedingAssessment.toRow(thisYear: Int) =
    AssessmentRow(this, BreedingAssessments.winterHardiness(winteringIn, winteringOut), outWinteringOpen = winteringIn != null && winteringOut == null && year < thisYear)
