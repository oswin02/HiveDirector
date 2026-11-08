package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestContainers
import de.oswaldpitscheider.hivedirector.core.model.repository.ContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

data class ContainerState(
    val loading: Boolean = true,
    val name: String = "",
    /** HV-29: null without a type. */
    val typeName: String? = null,
    /** HV-28: the type was deleted on another device. */
    val typeDeleted: Boolean = false,
    /** HV-31: the id and code of the batch in it; null while it is free. */
    val batch: Pair<UUID, String>? = null,
    /** The container no longer exists, e.g. after it was deleted. */
    val closed: Boolean = false,
)

/** HV-31: one container with the batch it holds; its tasks are shown by the tasks feature through `:app`. */
@HiltViewModel(assistedFactory = ContainerViewModel.Factory::class)
class ContainerViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    containers: HarvestContainerRepository,
    harvest: HarvestRepository,
    types: ContainerTypeRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): ContainerViewModel
    }

    val state: StateFlow<ContainerState> = combine(containers.observeAll(), harvest.observeBatches(), types.observeAll()) { list, batches, typeList ->
        val container = list.find { it.meta.id == id } ?: return@combine ContainerState(loading = false, closed = true)
        val type = container.typeId?.let { typeId -> typeList.find { it.meta.id == typeId } }
        ContainerState(
            loading = false,
            name = container.name,
            typeName = type?.name,
            typeDeleted = container.typeId != null && type == null,
            batch = HarvestContainers.holding(id, batches)?.let { it.meta.id to it.code },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ContainerState())
}
