package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.MatingNucs
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** RS-14: a hive of the type mating nuc that can be chosen; [name] is null for a deleted one that a nuc still names. */
data class NucHive(val id: UUID, val name: String?)

/** RS-14: the nucs added at once: the checked hives, the typed numbers and the day for all of them. */
data class NucsForm(val hiveIds: Set<UUID> = emptySet(), val numbers: String = "", val givenDate: LocalDate? = null)

/** Fields of the mating nuc forms that can show an error. */
enum class NucField { HIVE, NUMBER, DATE }

data class RearingNucsAddState(
    val today: LocalDate,
    val form: NucsForm,
    val loading: Boolean = true,
    /** RS-14: the active hives of the type mating nuc the series does not use yet, by number. */
    val hives: List<NucHive> = emptyList(),
    val errors: Map<NucField, ValidationError> = emptyMap(),
    val closed: Boolean = false,
)

/** RS-14: adds mating nucs to the series [seriesId]. */
@HiltViewModel(assistedFactory = RearingNucsAddViewModel.Factory::class)
class RearingNucsAddViewModel @AssistedInject constructor(
    @Assisted private val seriesId: UUID,
    private val rearing: RearingRepository,
    hives: HiveRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(seriesId: UUID): RearingNucsAddViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()
    private val _state = MutableStateFlow(RearingNucsAddState(today, NucsForm(givenDate = today)))
    val state: StateFlow<RearingNucsAddState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val cells = rearing.observeCells(seriesId).first()
            val offered = hives.observeAll().first()
                .filter { it.isFreeMatingNuc() && !MatingNucs.usesHive(cells, it.meta.id) }
                .toNucHives()
            _state.update { it.copy(loading = false, hives = offered) }
        }
    }

    fun update(form: NucsForm) = _state.update { it.copy(form = form, errors = emptyMap()) }

    fun toggle(hiveId: UUID) = _state.update {
        val chosen = if (hiveId in it.form.hiveIds) it.form.hiveIds - hiveId else it.form.hiveIds + hiveId
        it.copy(form = it.form.copy(hiveIds = chosen), errors = emptyMap())
    }

    fun save() {
        val state = _state.value
        val form = state.form
        // In the order of the list, not of the taps.
        val chosen = state.hives.map { it.id }.filter { it in form.hiveIds }
        val input = RearingNucsInput(chosen, RearingNucsInput.labelsOf(form.numbers), form.givenDate)
        viewModelScope.launch {
            val result = rearing.addCells(seriesId, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toNucErrors())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }
}

/** RS-14: an active hive of the type mating nuc (HT-02). */
internal fun Hive.isFreeMatingNuc(): Boolean = status == HiveStatus.ACTIVE && type == HiveType.MATING_NUC

/** LO-07: in natural order of their numbers. */
internal fun List<Hive>.toNucHives(): List<NucHive> = sortedWith(compareBy(NaturalOrder) { it.number.value }).map { NucHive(it.meta.id, it.displayName) }

internal fun Set<ValidationError>.toNucErrors(): Map<NucField, ValidationError> = buildMap {
    for (error in this@toNucErrors) {
        when (error) {
            ValidationError.REARING_NUC_HIVE_INVALID, ValidationError.REARING_NUC_HIVE_USED -> put(NucField.HIVE, error)
            ValidationError.DATE_IN_FUTURE -> put(NucField.DATE, error)
            else -> put(NucField.NUMBER, error)
        }
    }
}
