package de.oswaldpitscheider.hivedirector.feature.formation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID

/** CF-10: how the colony was formed; [motherName] is null for a mother colony that is deleted (CF-11) or not known. */
data class FormationLine(
    val id: UUID,
    val kind: FormationKind,
    val date: LocalDate,
    val motherId: UUID?,
    val motherName: String?,
    val source: String?,
)

/** CF-10: a colony formed from this colony. */
data class FormedLine(val formationId: UUID, val colonyId: UUID, val colonyName: String?, val kind: FormationKind, val date: LocalDate)

data class ColonyFormationSectionState(
    val loading: Boolean = true,
    val origins: List<FormationLine> = emptyList(),
    val formedFrom: List<FormedLine> = emptyList(),
)

/** CF-10, CF-11: the section of the colony detail about its formation and the colonies formed from it. */
@HiltViewModel(assistedFactory = ColonyFormationSectionViewModel.Factory::class)
class ColonyFormationSectionViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    formations: ColonyFormationRepository,
    colonies: ColonyRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyFormationSectionViewModel
    }

    // Eagerly: the section stays current while a form is on top of the colony.
    val state: StateFlow<ColonyFormationSectionState> = combine(formations.observeAll(), colonies.observeDisplayNames()) { all, names ->
        ColonyFormationSectionState(
            loading = false,
            origins = all.filter { it.colonyId == colonyId }
                .map { FormationLine(it.meta.id, it.kind, it.date, it.motherColonyId, it.motherColonyId?.let(names::get), it.source) },
            formedFrom = all.filter { it.motherColonyId == colonyId }
                .map { FormedLine(it.meta.id, it.colonyId, names[it.colonyId], it.kind, it.date) },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyFormationSectionState())
}
