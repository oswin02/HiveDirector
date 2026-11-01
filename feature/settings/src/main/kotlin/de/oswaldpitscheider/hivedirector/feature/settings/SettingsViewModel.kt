package de.oswaldpitscheider.hivedirector.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.SeasonIntervalsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SeasonPeriodInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.MonthDay
import javax.inject.Inject

/** One season period as shown in the form: start day and month, and the days as typed. */
data class SeasonRow(val month: Int, val day: Int, val days: String)

data class SettingsState(
    val loading: Boolean = true,
    val seasons: List<SeasonRow> = emptyList(),
    /** By row index. */
    val seasonErrors: Map<Int, ValidationError> = emptyMap(),
    /** The shown periods are the stored ones. */
    val seasonsSaved: Boolean = true,
    val reminderTime: LocalTime = LocalTime.of(8, 0),
) {
    val canAddSeason: Boolean get() = seasons.size < SeasonIntervals.MAX_PERIODS
    val canRemoveSeason: Boolean get() = seasons.size > 1
}

/** Device settings: season default intervals (RM-03) and the time of day for notifications (RM-31). */
@HiltViewModel
class SettingsViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val seasons = settings.seasonIntervals.first().toRows()
            _state.update { it.copy(loading = false, seasons = seasons) }
        }
        viewModelScope.launch {
            settings.reminderTime.collect { time -> _state.update { it.copy(reminderTime = time) } }
        }
    }

    fun updateSeason(index: Int, row: SeasonRow) =
        _state.update { it.copy(seasons = it.seasons.toMutableList().also { rows -> rows[index] = row }, seasonsSaved = false) }

    /** A new period starts on the first of the month after the last one, with its days. */
    fun addSeason() = _state.update { state ->
        if (!state.canAddSeason) return@update state
        val last = state.seasons.last()
        val taken = state.seasons.map { it.month to it.day }.toSet()
        val month = (1..12).map { (last.month + it - 1) % 12 + 1 }.firstOrNull { (it to 1) !in taken } ?: last.month
        state.copy(seasons = state.seasons + SeasonRow(month, 1, last.days), seasonsSaved = false)
    }

    fun removeSeason(index: Int) = _state.update { state ->
        if (!state.canRemoveSeason) return@update state
        state.copy(seasons = state.seasons.filterIndexed { i, _ -> i != index }, seasonErrors = emptyMap(), seasonsSaved = false)
    }

    fun saveSeasons() {
        val rows = _state.value.seasons
        val parsed = rows.map { parseWholeNumber(it.days) }
        val formatErrors = parsed.withIndex().filter { it.value is Validated.Invalid }.associate { it.index to ValidationError.NUMBER_INVALID_FORMAT }
        if (formatErrors.isNotEmpty()) {
            _state.update { it.copy(seasonErrors = formatErrors) }
            return
        }
        val input = SeasonIntervalsInput(
            rows.mapIndexed { i, row -> SeasonPeriodInput(MonthDay.of(row.month, row.day), (parsed[i] as Validated.Valid).value) },
        )
        val seasons = input.toSeasonIntervals()
        if (seasons == null) {
            _state.update { it.copy(seasonErrors = input.rowErrors()) }
            return
        }
        viewModelScope.launch {
            settings.setSeasonIntervals(seasons)
            _state.update { it.copy(seasons = seasons.toRows(), seasonErrors = emptyMap(), seasonsSaved = true) }
        }
    }

    /** RM-31: applies at once; the notifications are rescheduled from the new time (RM-35). */
    fun setReminderTime(time: LocalTime) {
        viewModelScope.launch { settings.setReminderTime(time) }
    }
}

private fun SeasonIntervals.toRows(): List<SeasonRow> = periods.map { SeasonRow(it.start.monthValue, it.start.dayOfMonth, it.intervalDays.toString()) }
