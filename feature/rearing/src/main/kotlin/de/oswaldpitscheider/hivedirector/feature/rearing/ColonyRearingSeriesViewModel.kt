package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingQueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/** RS-32: the series of the queen cell of a colony; [name] is null when it is deleted (SA-13). */
data class ColonySeries(val id: UUID, val name: String?)

data class ColonyRearingSeriesState(
    val series: ColonySeries? = null,
    /** RS-32: an active colony without a queen offers one, while the series exists. */
    val offersQueen: Boolean = false,
    /** Why no queen was made. */
    val error: ValidationError? = null,
)

/** RS-32: on the page of a colony formed with a queen cell, its rearing series and "Create queen". */
@HiltViewModel(assistedFactory = ColonyRearingSeriesViewModel.Factory::class)
class ColonyRearingSeriesViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    formations: ColonyFormationRepository,
    rearing: RearingRepository,
    queens: QueenRepository,
    colonies: ColonyRepository,
    private val rearingQueens: RearingQueenRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyRearingSeriesViewModel
    }

    private val error = MutableStateFlow<ValidationError?>(null)

    val state: StateFlow<ColonyRearingSeriesState> = combine(
        formations.observeOfColony(colonyId), rearing.observeSeries(), queens.observeAssignments(), colonies.observeAll(), error,
    ) { formed, series, assignments, colonyList, error ->
        val seriesId = formed.firstNotNullOfOrNull { it.rearingSeriesId } ?: return@combine ColonyRearingSeriesState()
        val found = series.find { it.meta.id == seriesId }
        val active = colonyList.any { it.meta.id == colonyId && it.status == ColonyStatus.ACTIVE }
        val offers = found != null && active && Queens.current(colonyId, assignments) == null
        ColonyRearingSeriesState(ColonySeries(seriesId, found?.name), offers, error.takeIf { offers })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyRearingSeriesState())

    fun createQueen() {
        error.value = null
        viewModelScope.launch {
            val result = rearingQueens.createForColony(colonyId)
            error.value = (result as? WriteResult.Rejected)?.errors?.first()
        }
    }
}
