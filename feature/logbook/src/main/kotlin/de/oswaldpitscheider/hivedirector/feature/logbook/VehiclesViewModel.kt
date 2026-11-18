package de.oswaldpitscheider.hivedirector.feature.logbook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.repository.VehicleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.VehicleInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/** The dialog that adds a vehicle, or changes the one with [id]. */
data class VehicleEdit(val id: UUID?, val name: String, val plate: String, val active: Boolean = true)

data class VehiclesState(
    val vehicles: List<Vehicle> = emptyList(),
    val editing: VehicleEdit? = null,
    val error: ValidationError? = null,
)

/** Adds, renames and deactivates vehicles (VL-01). */
@HiltViewModel
class VehiclesViewModel @Inject constructor(private val repository: VehicleRepository) : ViewModel() {

    private data class Dialog(val editing: VehicleEdit? = null, val error: ValidationError? = null)

    private val dialog = MutableStateFlow(Dialog())

    val state: StateFlow<VehiclesState> = combine(repository.observeAll(), dialog) { list, d ->
        VehiclesState(list, d.editing, d.error)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, VehiclesState())

    fun startAdding() = dialog.update { Dialog(VehicleEdit(null, "", "")) }

    fun startEditing(id: UUID) {
        val vehicle = state.value.vehicles.find { it.meta.id == id } ?: return
        dialog.update { Dialog(VehicleEdit(id, vehicle.name, vehicle.plate.orEmpty(), vehicle.active)) }
    }

    fun cancelEditing() = dialog.update { Dialog() }

    /** Saves the dialog; [active] marks a saved vehicle inactive or active again (LF-23), an inactive one is offered no more. */
    fun save(id: UUID?, name: String, plate: String?, active: Boolean? = null) {
        viewModelScope.launch {
            val input = VehicleInput(name, plate)
            val result = if (id == null) repository.create(input) else repository.update(id, input)
            if (result is WriteResult.Saved && id != null && active != null) repository.setActive(id, active)
            dialog.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(error = result.errors.first())
                    else -> Dialog()
                }
            }
        }
    }
}
