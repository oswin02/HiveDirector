package de.oswaldpitscheider.hivedirector.feature.settings

import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.ThemeMode
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.LabelPageInput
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

/** One season period as shown in the form: start day and month, and the days as typed, or a winter rest (RM-41). */
data class SeasonRow(val month: Int, val day: Int, val days: String, val rest: Boolean = false)

/** The label page as typed, all in whole mm (QR-11). */
data class LabelPageForm(
    val labelWidthMm: String,
    val labelHeightMm: String,
    val marginMm: String,
    val gapMm: String,
)

/** Fields of the label page that show an error; [PAGE] is the whole grid not fitting on A4 (QR-14). */
enum class LabelPageField { WIDTH, HEIGHT, MARGIN, GAP, PAGE }

data class SettingsState(
    val loading: Boolean = true,
    val seasons: List<SeasonRow> = emptyList(),
    /** By row index. */
    val seasonErrors: Map<Int, ValidationError> = emptyMap(),
    /** The shown periods are the stored ones. */
    val seasonsSaved: Boolean = true,
    val reminderTime: LocalTime = LocalTime.of(8, 0),
    val labelPage: LabelPageForm = LabelPage.DEFAULT.toForm(),
    val labelPageErrors: Map<LabelPageField, ValidationError> = emptyMap(),
    /** The shown label page is the stored one. */
    val labelPageSaved: Boolean = true,
    /** LF-01: Android's dynamic colours instead of the honey colours. */
    val wallpaperColours: Boolean = false,
    /** LF-09: light, dark or like the system. */
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** BU-02: the extended view with the business area and the breeding functions. */
    val extendedView: Boolean = false,
    /** QR-29: the line with the app icon on the labels. */
    val labelAppLine: Boolean = true,
    /** QR-56: the consent for Google's scanning library. */
    val scannerConsent: Boolean = false,
    /** QR-30: the hive type on the labels. */
    val labelTypeLine: Boolean = false,
    /** QR-49: who can read new labels. */
    val labelCodes: LabelCodes = LabelCodes.ANY_CAMERA,
) {
    /** Columns and rows for the typed label page (QR-11); null while it is not valid. */
    val labelGrid: Pair<Int, Int>? get() = (labelPage.toInput()?.toLabelPage() as? Validated.Valid)?.value?.let { it.columns to it.rows }

    val canAddSeason: Boolean get() = seasons.size < SeasonIntervals.MAX_PERIODS
    val canRemoveSeason: Boolean get() = seasons.size > 1
}

/** Device settings: season default intervals (RM-03), the time of day for notifications (RM-31), the label page (QR-11) and the colours (LF-01). */
@HiltViewModel
class SettingsViewModel @Inject constructor(private val settings: SettingsRepository, private val view: ViewMode) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val seasons = settings.seasonIntervals.first().toRows()
            val labelPage = settings.labelPage.first().toForm()
            _state.update { it.copy(loading = false, seasons = seasons, labelPage = labelPage) }
        }
        viewModelScope.launch {
            settings.reminderTime.collect { time -> _state.update { it.copy(reminderTime = time) } }
        }
        viewModelScope.launch {
            settings.themeMode.collect { mode -> _state.update { it.copy(themeMode = mode) } }
        }
        viewModelScope.launch {
            settings.wallpaperColours.collect { on -> _state.update { it.copy(wallpaperColours = on) } }
        }
        viewModelScope.launch {
            view.extended.collect { on -> _state.update { it.copy(extendedView = on) } }
        }
        viewModelScope.launch {
            settings.scannerConsent.collect { agreed -> _state.update { it.copy(scannerConsent = agreed) } }
        }
        viewModelScope.launch {
            settings.labelAppLine.collect { on -> _state.update { it.copy(labelAppLine = on) } }
        }
        viewModelScope.launch {
            settings.labelTypeLine.collect { on -> _state.update { it.copy(labelTypeLine = on) } }
        }
        viewModelScope.launch {
            settings.labelCodes.collect { codes -> _state.update { it.copy(labelCodes = codes) } }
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
        val parsed = rows.map { if (it.rest) Validated.Valid(null) else parseWholeNumber(it.days) }
        val formatErrors = parsed.withIndex().filter { it.value is Validated.Invalid }.associate { it.index to ValidationError.NUMBER_INVALID_FORMAT }
        if (formatErrors.isNotEmpty()) {
            _state.update { it.copy(seasonErrors = formatErrors) }
            return
        }
        val input = SeasonIntervalsInput(
            rows.mapIndexed { i, row -> SeasonPeriodInput(MonthDay.of(row.month, row.day), (parsed[i] as Validated.Valid).value, row.rest) },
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

    fun updateLabelPage(form: LabelPageForm) = _state.update { it.copy(labelPage = form, labelPageSaved = false) }

    /** QR-11, QR-14: saved only when every value is in range and the grid fits on A4. */
    fun saveLabelPage() {
        val form = _state.value.labelPage
        val fields = listOf(
            LabelPageField.WIDTH to form.labelWidthMm,
            LabelPageField.HEIGHT to form.labelHeightMm,
            LabelPageField.MARGIN to form.marginMm,
            LabelPageField.GAP to form.gapMm,
        ).associate { (field, text) -> field to parseWholeNumber(text) }
        val formatErrors = fields.filterValues { it is Validated.Invalid }.mapValues { ValidationError.NUMBER_INVALID_FORMAT }
        if (formatErrors.isNotEmpty()) {
            _state.update { it.copy(labelPageErrors = formatErrors) }
            return
        }
        when (val result = form.toInput()!!.toLabelPage()) {
            is Validated.Invalid -> _state.update { it.copy(labelPageErrors = result.errors.associateBy { error -> error.labelField() }) }
            is Validated.Valid -> viewModelScope.launch {
                settings.setLabelPage(result.value)
                _state.update { it.copy(labelPage = result.value.toForm(), labelPageErrors = emptyMap(), labelPageSaved = true) }
            }
        }
    }

    /** LF-09: applies at once to the whole app. */
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    /** QR-56: withdraws the consent as easily as it was given (QR-55). */
    fun setScannerConsent(agreed: Boolean) {
        viewModelScope.launch { settings.setScannerConsent(agreed) }
    }

    fun setLabelAppLine(on: Boolean) {
        viewModelScope.launch { settings.setLabelAppLine(on) }
    }

    fun setLabelTypeLine(on: Boolean) {
        viewModelScope.launch { settings.setLabelTypeLine(on) }
    }

    fun setLabelCodes(codes: LabelCodes) {
        viewModelScope.launch { settings.setLabelCodes(codes) }
    }

    /** BU-02: switches between the simplified and the extended view. */
    fun setExtendedView(on: Boolean) {
        viewModelScope.launch { view.setExtended(on) }
    }

    fun setWallpaperColours(on: Boolean) {
        viewModelScope.launch { settings.setWallpaperColours(on) }
    }

    /** RM-31: applies at once; the notifications are rescheduled from the new time (RM-35). */
    fun setReminderTime(time: LocalTime) {
        viewModelScope.launch { settings.setReminderTime(time) }
    }
}

private fun LabelPage.toForm() = LabelPageForm("$labelWidthMm", "$labelHeightMm", "$marginMm", "$gapMm")

/** The typed values as numbers; null while one is not a whole number. */
private fun LabelPageForm.toInput(): LabelPageInput? {
    val values = listOf(labelWidthMm, labelHeightMm, marginMm, gapMm).map { (parseWholeNumber(it) as? Validated.Valid)?.value to it }
    if (values.any { (number, text) -> number == null && text.isNotBlank() }) return null
    val (width, height, margin, gap) = values.map { it.first }
    return LabelPageInput(width, height, margin, gap)
}

private fun ValidationError.labelField(): LabelPageField = when (this) {
    ValidationError.LABEL_WIDTH_OUT_OF_RANGE -> LabelPageField.WIDTH
    ValidationError.LABEL_HEIGHT_OUT_OF_RANGE -> LabelPageField.HEIGHT
    ValidationError.LABEL_MARGIN_OUT_OF_RANGE -> LabelPageField.MARGIN
    ValidationError.LABEL_GAP_OUT_OF_RANGE -> LabelPageField.GAP
    else -> LabelPageField.PAGE
}

private fun SeasonIntervals.toRows(): List<SeasonRow> = periods.map { SeasonRow(it.start.monthValue, it.start.dayOfMonth, it.intervalDays?.toString().orEmpty(), it.rest) }
