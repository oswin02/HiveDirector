package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.MatingStationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.OpeningDateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.WeeklyOpeningInput
import de.oswaldpitscheider.hivedirector.core.ui.format.formatEuroInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The fields of the form of a mating station that can be rejected (RS-24). */
enum class StationField { NAME, NUMBER, DRONE_COLONY, DRONE_LINE, SEASON, OPENINGS, DATES, MEETING_POINT, FEE, PHONE }

data class MatingStationEditState(
    val isNew: Boolean,
    val loading: Boolean = true,
    val form: MatingStationInput = MatingStationInput(),
    val errors: Map<StationField, ValidationError> = emptyMap(),
    /** RS-24: what is wrong with a weekly time or a single date, by its row. */
    val openingErrors: Map<Int, ValidationError> = emptyMap(),
    val dateErrors: Map<Int, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** RS-28: how many tasks of series the change moved, shown before the form closes. */
    val changedTasks: Int? = null,
    val closed: Boolean = false,
)

/** RS-23, RS-24, RS-26: creates a mating station when [id] is null, otherwise changes or deletes it. */
@HiltViewModel(assistedFactory = MatingStationEditViewModel.Factory::class)
class MatingStationEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val stations: MatingStationRepository,
    private val settings: SettingsRepository,
    private val texts: RearingTaskTexts,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): MatingStationEditViewModel
    }

    private val _state = MutableStateFlow(MatingStationEditState(isNew = id == null))
    val state: StateFlow<MatingStationEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val station = id?.let { stations.observe(it).first() }
            _state.update { it.copy(loading = false, form = station?.toForm() ?: MatingStationInput(), closed = id != null && station == null) }
        }
    }

    fun update(form: MatingStationInput) =
        _state.update { it.copy(form = form, errors = emptyMap(), openingErrors = emptyMap(), dateErrors = emptyMap()) }

    fun addOpening() = change {
        if (openings.size < MatingStation.MAX_OPENINGS) copy(openings = openings + WeeklyOpeningInput()) else this
    }

    fun removeOpening(index: Int) = change { copy(openings = openings.filterIndexed { at, _ -> at != index }) }

    fun addOpeningDate() = change {
        if (openingDates.size < MatingStation.MAX_OPENING_DATES) copy(openingDates = openingDates + OpeningDateInput()) else this
    }

    fun removeOpeningDate(index: Int) = change { copy(openingDates = openingDates.filterIndexed { at, _ -> at != index }) }

    private fun change(change: MatingStationInput.() -> MatingStationInput) = update(_state.value.form.change())

    fun save() {
        val form = _state.value.form
        viewModelScope.launch {
            val id = id
            if (id == null) {
                when (val result = stations.create(form)) {
                    is WriteResult.Rejected -> reject(form, result.errors)
                    is WriteResult.Saved, WriteResult.NotFound -> _state.update { it.copy(closed = true) }
                }
                return@launch
            }
            when (val result = stations.update(id, MatingStationRequest(form, texts, settings.myPerson.first()))) {
                is WriteResult.Rejected -> reject(form, result.errors)
                is WriteResult.Saved -> {
                    val count = result.value.changedTasks
                    _state.update { if (count > 0) it.copy(changedTasks = count) else it.copy(closed = true) }
                }
                WriteResult.NotFound -> _state.update { it.copy(closed = true) }
            }
        }
    }

    private fun reject(form: MatingStationInput, errors: Set<ValidationError>) = _state.update { state ->
        state.copy(
            errors = errors.mapNotNull { error -> error.field()?.let { it to error } }.toMap(),
            openingErrors = rows(form.openings.map { it.error() }),
            dateErrors = rows(form.openingDates.map { it.error() }),
        )
    }

    private fun rows(errors: List<ValidationError?>): Map<Int, ValidationError> =
        errors.withIndex().mapNotNull { (row, error) -> error?.let { row to it } }.toMap()

    fun acknowledgeChanges() = _state.update { it.copy(changedTasks = null, closed = true) }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            stations.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

/** The field an error stands at; null for the errors of a row, which stand at that row. */
private fun ValidationError.field(): StationField? = when (this) {
    ValidationError.STATION_NAME_MISSING, ValidationError.STATION_NAME_TOO_LONG -> StationField.NAME
    ValidationError.STATION_NUMBER_TOO_LONG -> StationField.NUMBER
    ValidationError.STATION_DRONE_COLONY_TOO_LONG -> StationField.DRONE_COLONY
    ValidationError.STATION_DRONE_LINE_TOO_LONG -> StationField.DRONE_LINE
    ValidationError.STATION_SEASON_END_BEFORE_START -> StationField.SEASON
    ValidationError.STATION_TOO_MANY_OPENINGS -> StationField.OPENINGS
    ValidationError.STATION_TOO_MANY_DATES -> StationField.DATES
    ValidationError.STATION_MEETING_POINT_TOO_LONG -> StationField.MEETING_POINT
    ValidationError.STATION_FEE_INVALID -> StationField.FEE
    ValidationError.PHONE_INVALID -> StationField.PHONE
    else -> null
}

private fun MatingStation.toForm() = MatingStationInput(
    name = name, number = number.orEmpty(), droneColony = droneColony.orEmpty(), droneLine = droneLine.orEmpty(),
    seasonStart = seasonStart, seasonEnd = seasonEnd, openings = openings.map { WeeklyOpeningInput(it.weekday, it.from, it.to) },
    openingDates = openingDates.map { OpeningDateInput(it.date, it.from, it.to) }, meetingPoint = meetingPoint.orEmpty(),
    fee = feeCents?.let { formatEuroInput(it) }.orEmpty(), wardenName = wardenName.orEmpty(), wardenPhone = wardenPhone.orEmpty(),
    notes = notes.orEmpty(),
)
