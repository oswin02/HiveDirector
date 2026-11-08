package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestContainers
import de.oswaldpitscheider.hivedirector.core.model.repository.ContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** HV-26: a container with the code of the batch in it, null while it is free; HV-29: its type. */
data class ContainerRow(
    val id: UUID,
    val name: String,
    val batchCode: String?,
    val typeName: String? = null,
    /** HV-28: the type was deleted on another device. */
    val typeDeleted: Boolean = false,
    /** HV-31: the number of its open tasks. */
    val openTasks: Int = 0,
)

/** HV-29: a container type the dialog offers. */
data class ContainerTypeChoice(val id: UUID, val name: String)

/** The dialog for adding ([id] null) or changing a container. */
data class ContainerForm(
    val id: UUID? = null,
    val name: String = "",
    /** HV-29: null for no type. */
    val typeId: UUID? = null,
    val error: ValidationError? = null,
    /** LF-13: the deletion waits for the confirmation. */
    val confirmingDelete: Boolean = false,
)

data class ContainersState(
    val loading: Boolean = true,
    val rows: List<ContainerRow> = emptyList(),
    val form: ContainerForm? = null,
    /** HV-29: the types the dialog offers, in natural order. */
    val types: List<ContainerTypeChoice> = emptyList(),
    /** QR-43: the containers chosen for labels, in the order they were chosen. */
    val selected: List<UUID> = emptyList(),
)

/** The containers of the honey harvest: add, rename, delete (HV-26); a selection for labels (QR-43). */
@HiltViewModel
class ContainersViewModel @Inject constructor(
    private val containers: HarvestContainerRepository,
    harvest: HarvestRepository,
    types: ContainerTypeRepository,
    tasks: TaskRepository,
) : ViewModel() {

    private val form = MutableStateFlow<ContainerForm?>(null)
    private val selected = MutableStateFlow<List<UUID>>(emptyList())

    private val lists = combine(containers.observeAll(), harvest.observeBatches(), types.observeAll(), tasks.observeOpen(), ::ContainerLists)

    val state: StateFlow<ContainersState> = combine(lists, form, selected) { (list, batches, typeList, open), form, selected ->
        val names = typeList.associate { it.meta.id to it.name }
        val openTasks = open.mapNotNull { it.containerId }.groupingBy { it }.eachCount()
        ContainersState(
            loading = false,
            rows = list.map {
                ContainerRow(
                    it.meta.id, it.name, HarvestContainers.holding(it.meta.id, batches)?.code, names[it.typeId], it.typeId != null && it.typeId !in names,
                    openTasks[it.meta.id] ?: 0,
                )
            },
            form = form,
            types = typeList.map { ContainerTypeChoice(it.meta.id, it.name) },
            selected = selected,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ContainersState())

    fun startAdd() {
        form.value = ContainerForm()
    }

    fun startEdit(id: UUID) {
        viewModelScope.launch {
            val container = containers.observeAll().first().find { it.meta.id == id } ?: return@launch
            form.value = ContainerForm(id = container.meta.id, name = container.name, typeId = container.typeId)
        }
    }

    fun edit(name: String) = form.update { it?.copy(name = name, error = null) }

    fun pickType(typeId: UUID?) = form.update { it?.copy(typeId = typeId) }

    fun cancel() {
        form.value = null
    }

    fun save() {
        val current = form.value ?: return
        val input = HarvestContainerInput(current.name, current.typeId)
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

private data class ContainerLists(
    val containers: List<HarvestContainer>,
    val batches: List<HarvestBatch>,
    val types: List<ContainerType>,
    val openTasks: List<Task>,
)
