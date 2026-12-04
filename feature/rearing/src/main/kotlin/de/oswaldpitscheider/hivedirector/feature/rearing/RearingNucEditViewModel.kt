package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.MatingNucs
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** RS-14: one mating nuc as typed: a hive or a free number. */
data class NucForm(
    val hiveId: UUID? = null,
    val number: String = "",
    val givenDate: LocalDate? = null,
    val outcome: RearingOutcome = RearingOutcome.OPEN,
)

data class RearingNucEditState(
    val today: LocalDate,
    val form: NucForm = NucForm(),
    val loading: Boolean = true,
    /** RS-14: the hives that can be chosen, with the one the nuc is in, also when it is retired or deleted. */
    val hives: List<NucHive> = emptyList(),
    val errors: Map<NucField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
)

/** RS-14: changes or removes the mating nuc [cellId] of the series [seriesId]. */
@HiltViewModel(assistedFactory = RearingNucEditViewModel.Factory::class)
class RearingNucEditViewModel @AssistedInject constructor(
    @Assisted("series") private val seriesId: UUID,
    @Assisted("cell") private val cellId: UUID,
    private val rearing: RearingRepository,
    hives: HiveRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("series") seriesId: UUID, @Assisted("cell") cellId: UUID): RearingNucEditViewModel
    }

    private val _state = MutableStateFlow(RearingNucEditState(clock.now().atZone(zones.zone()).toLocalDate()))
    val state: StateFlow<RearingNucEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val cells = rearing.observeCells(seriesId).first()
            val cell = cells.find { it.meta.id == cellId }
            if (cell == null) {
                _state.update { it.copy(loading = false, closed = true) }
                return@launch
            }
            val all = hives.observeAll().first()
            val others = cells.filter { it.meta.id != cellId }
            val offered = all.filter { it.meta.id == cell.hiveId || (it.isFreeMatingNuc() && !MatingNucs.usesHive(others, it.meta.id)) }.toNucHives()
            val gone = cell.hiveId?.takeIf { id -> all.none { it.meta.id == id } }?.let { NucHive(it, null) }
            _state.update {
                it.copy(loading = false, hives = offered + listOfNotNull(gone), form = NucForm(cell.hiveId, cell.label.orEmpty(), cell.givenDate, cell.outcome))
            }
        }
    }

    fun update(new: NucForm) = _state.update { state ->
        var form = new
        // RS-14: a hive or a number: the one chosen last stays.
        if (new.hiveId != state.form.hiveId && new.hiveId != null) form = form.copy(number = "")
        if (new.number != state.form.number && new.number.isNotBlank()) form = form.copy(hiveId = null)
        state.copy(form = form, errors = emptyMap())
    }

    fun save() {
        val form = _state.value.form
        val input = RearingNucInput(form.hiveId, form.number, form.givenDate, form.outcome)
        viewModelScope.launch {
            val result = rearing.updateCell(cellId, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toNucErrors())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        viewModelScope.launch {
            rearing.deleteCell(cellId)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}
