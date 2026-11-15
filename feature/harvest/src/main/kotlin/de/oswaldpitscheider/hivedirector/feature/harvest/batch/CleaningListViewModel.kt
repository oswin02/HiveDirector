package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestCleaningRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** HQ-13: a cleaning in the list. */
data class CleaningRow(val id: UUID, val date: LocalDate, val cleaned: Set<CleaningItem>, val checked: Set<CleaningCheck>, val agent: String?)

data class CleaningYear(val year: Int, val rows: List<CleaningRow>)

data class CleaningListState(val loading: Boolean = true, val years: List<CleaningYear> = emptyList())

/** The cleanings of the extraction room by year, newest first (HQ-13). */
@HiltViewModel
class CleaningListViewModel @Inject constructor(cleanings: HarvestCleaningRepository) : ViewModel() {
    val state: StateFlow<CleaningListState> = cleanings.observeAll().map { list ->
        CleaningListState(
            loading = false,
            years = list.sortedByDescending { it.date }.groupBy { it.date.year }.map { (year, rows) ->
                CleaningYear(year, rows.map { CleaningRow(it.meta.id, it.date, it.cleaned, it.checked, it.agent) })
            },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CleaningListState())
}
