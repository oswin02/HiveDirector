package de.oswaldpitscheider.hivedirector.feature.settings.hivetypes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelColours
import kotlinx.coroutines.flow.first
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.OwnHiveTypeInput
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

data class OwnTypeRow(val id: UUID, val name: String, val hives: Int, val colour: LabelColour = LabelColour.TEAL)

/** The dialog for adding ([id] null) or editing an own type. */
data class OwnTypeForm(
    val id: UUID? = null,
    val name: String = "",
    /** HT-10: the label colour. */
    val colour: LabelColour = LabelColour.TEAL,
    val error: ValidationError? = null,
    /** HT-06: deleting was refused because this many hives have the type. */
    val inUseBy: Int? = null,
    /** LF-13: the deletion waits for the confirmation. */
    val confirmingDelete: Boolean = false,
)

data class OwnHiveTypesState(
    val loading: Boolean = true,
    val types: List<OwnTypeRow> = emptyList(),
    val form: OwnTypeForm? = null,
)

/** The own hive types of the operation (HT-04 to HT-06). */
@HiltViewModel
class OwnHiveTypesViewModel @Inject constructor(private val types: OwnHiveTypeRepository) : ViewModel() {

    private val form = MutableStateFlow<OwnTypeForm?>(null)

    val state: StateFlow<OwnHiveTypesState> = combine(types.observeAll(), types.observeUsage(), form) { list, usage, form ->
        OwnHiveTypesState(loading = false, types = list.map { OwnTypeRow(it.meta.id, it.name, usage[it.meta.id] ?: 0, it.colour) }, form = form)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, OwnHiveTypesState())

    /** HT-10: a new type is offered the first free colour. */
    fun startAdd() {
        viewModelScope.launch { form.value = OwnTypeForm(colour = LabelColours.suggest(types.observeAll().first())) }
    }

    fun startEdit(id: UUID) {
        val row = state.value.types.find { it.id == id } ?: return
        form.value = OwnTypeForm(id = row.id, name = row.name, colour = row.colour)
    }

    fun edit(name: String) = form.update { it?.copy(name = name, error = null, inUseBy = null) }

    fun pickColour(colour: LabelColour) = form.update { it?.copy(colour = colour) }

    fun cancel() {
        form.value = null
    }

    fun save() {
        val current = form.value ?: return
        val input = OwnHiveTypeInput(current.name, current.colour)
        viewModelScope.launch {
            val result = if (current.id == null) types.create(input) else types.update(current.id, input)
            when (result) {
                is WriteResult.Saved -> form.value = null
                is WriteResult.Rejected -> form.update { it?.copy(error = result.errors.first()) }
                WriteResult.NotFound -> form.value = null
            }
        }
    }

    /** LF-13: asks first; HT-06: a type that hives have is not asked about, the app says how many hives have it. */
    fun requestDelete() {
        val id = form.value?.id ?: return
        val hives = state.value.types.find { it.id == id }?.hives ?: 0
        form.update { it?.copy(inUseBy = hives.takeIf { count -> count > 0 }, confirmingDelete = hives == 0) }
    }

    fun dismissDelete() = form.update { it?.copy(confirmingDelete = false) }

    /** HT-06: deletes the type of the open dialog, or says how many hives have it. */
    fun delete() {
        val id = form.value?.id ?: return
        viewModelScope.launch {
            when (types.delete(id)) {
                is WriteResult.Rejected -> form.update { it?.copy(inUseBy = state.value.types.find { row -> row.id == id }?.hives) }
                is WriteResult.Saved, WriteResult.NotFound -> form.value = null
            }
        }
    }
}
