package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestContainers
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** HV-26: a container with the code of the batch in it, null while it is free. */
data class ContainerRow(val id: UUID, val name: String, val batchCode: String?)

/** The dialog for adding ([id] null) or changing a container. */
data class ContainerForm(
    val id: UUID? = null,
    val name: String = "",
    val error: ValidationError? = null,
    /** LF-13: the deletion waits for the confirmation. */
    val confirmingDelete: Boolean = false,
)

data class ContainersState(
    val loading: Boolean = true,
    val rows: List<ContainerRow> = emptyList(),
    val form: ContainerForm? = null,
    /** QR-43: the containers chosen for labels, in the order they were chosen. */
    val selected: List<UUID> = emptyList(),
)

/** The containers of the honey harvest: add, rename, delete (HV-26); a selection for labels (QR-43). */
@HiltViewModel
class ContainersViewModel @Inject constructor(
    private val containers: HarvestContainerRepository,
    harvest: HarvestRepository,
) : ViewModel() {

    private val form = MutableStateFlow<ContainerForm?>(null)
    private val selected = MutableStateFlow<List<UUID>>(emptyList())

    val state: StateFlow<ContainersState> = combine(containers.observeAll(), harvest.observeBatches(), form, selected) { list, batches, form, selected ->
        ContainersState(
            loading = false,
            rows = list.map { ContainerRow(it.meta.id, it.name, HarvestContainers.holding(it.meta.id, batches)?.code) },
            form = form,
            selected = selected,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ContainersState())

    fun startAdd() {
        form.value = ContainerForm()
    }

    fun startEdit(id: UUID) {
        val row = state.value.rows.find { it.id == id } ?: return
        form.value = ContainerForm(id = row.id, name = row.name)
    }

    fun edit(name: String) = form.update { it?.copy(name = name, error = null) }

    fun cancel() {
        form.value = null
    }

    fun save() {
        val current = form.value ?: return
        val input = HarvestContainerInput(current.name)
        viewModelScope.launch {
            val result = if (current.id == null) containers.create(input) else containers.update(current.id, input)
            when (result) {
                is WriteResult.Saved, WriteResult.NotFound -> form.value = null
                is WriteResult.Rejected -> form.update { it?.copy(error = result.errors.first()) }
            }
        }
    }

    /** LF-13: asks first. */
    fun requestDelete() = form.update { it?.takeIf { f -> f.id != null }?.copy(confirmingDelete = true) ?: it }

    fun dismissDelete() = form.update { it?.copy(confirmingDelete = false) }

    fun delete() {
        val id = form.value?.id ?: return
        viewModelScope.launch {
            containers.delete(id)
            selected.update { it - id }
            form.value = null
        }
    }

    fun toggleSelection(id: UUID) = selected.update { if (id in it) it - id else it + id }

    fun clearSelection() {
        selected.value = emptyList()
    }
}
