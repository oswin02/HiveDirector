package de.oswaldpitscheider.hivedirector.feature.formation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** CF-12: one line of the list; [motherName] is null for a mother colony that is deleted (CF-11) or not known. */
data class FormationRow(
    val id: UUID,
    val kind: FormationKind,
    val date: LocalDate,
    val colonyId: UUID,
    val colonyName: String?,
    val motherId: UUID?,
    val motherName: String?,
)

data class FormedColoniesState(
    val loading: Boolean = true,
    val rows: List<FormationRow> = emptyList(),
    /** The years that have formations, newest first. */
    val years: List<Int> = emptyList(),
    val year: Int? = null,
    val kind: FormationKind? = null,
)

/** CF-12: the formed colonies, newest first, filtered by year and kind. */
@HiltViewModel
class FormedColoniesViewModel @Inject constructor(
    formations: ColonyFormationRepository,
    colonies: ColonyRepository,
) : ViewModel() {
    private data class Filter(val year: Int? = null, val kind: FormationKind? = null)

    private val filter = MutableStateFlow(Filter())

    val state: StateFlow<FormedColoniesState> = combine(formations.observeAll(), colonies.observeDisplayNames(), filter) { all, names, f ->
        val rows = all.filter { (f.year == null || it.date.year == f.year) && (f.kind == null || it.kind == f.kind) }
            .map { FormationRow(it.meta.id, it.kind, it.date, it.colonyId, names[it.colonyId], it.motherColonyId, it.motherColonyId?.let(names::get)) }
        FormedColoniesState(loading = false, rows = rows, years = all.map { it.date.year }.distinct().sortedDescending(), year = f.year, kind = f.kind)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FormedColoniesState())

    fun setYear(year: Int?) = filter.update { it.copy(year = year) }

    fun setKind(kind: FormationKind?) = filter.update { it.copy(kind = kind) }
}
