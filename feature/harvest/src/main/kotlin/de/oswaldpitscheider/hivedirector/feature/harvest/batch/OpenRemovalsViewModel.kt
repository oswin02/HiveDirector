package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiaryOnDate
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestRemovals
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** HV-21: a removal that is in no extraction; [colonyName] is null for a deleted colony or one without a name. */
data class OpenRemovalRow(
    val id: UUID,
    val colonyId: UUID,
    val colonyName: String?,
    val date: LocalDate,
    val combs: Int?,
    val amount: Grams?,
    val amountEntered: Boolean,
    val honeyType: String?,
)

/** The open removals at one apiary; [apiaryName] is null where the colony's hive had none on that date. */
data class OpenRemovalGroup(val apiaryName: String?, val removals: List<OpenRemovalRow>)

data class OpenRemovalsState(val loading: Boolean = true, val groups: List<OpenRemovalGroup> = emptyList())

/** HV-21: "Not extracted yet": the removals in no extraction, grouped by the apiary on their date, newest first. */
@HiltViewModel
class OpenRemovalsViewModel @Inject constructor(
    removals: HarvestRemovalRepository,
    extractions: HarvestExtractionRepository,
    colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
) : ViewModel() {
    val state: StateFlow<OpenRemovalsState> = combine(
        removals.observeAll(),
        extractions.observeAll(),
        colonies.observeDisplayNames(),
        ApiaryOnDate.observe(colonies.observeAllPlacements(), hives.observeAllStays(), apiaries.observeAll()),
    ) { removalList, extractionList, names, apiaryOn ->
        val groups = HarvestRemovals.open(removalList, extractionList)
            .sortedByDescending { it.date }
            .groupBy { apiaryOn.of(it.colonyId, it.date) }
            .map { (apiaryName, list) ->
                OpenRemovalGroup(apiaryName, list.map { OpenRemovalRow(it.meta.id, it.colonyId, names[it.colonyId], it.date, it.combs, it.amount, it.amountEntered, it.honeyType) })
            }
            .sortedWith(compareBy(nullsLast(NaturalOrder)) { it.apiaryName })
        OpenRemovalsState(loading = false, groups = groups)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, OpenRemovalsState())
}
