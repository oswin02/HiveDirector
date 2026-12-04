package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingFigures
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.calculation.StationDays
import de.oswaldpitscheider.hivedirector.core.model.calculation.StationSchedule
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRepository
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingSchedule
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingSeriesRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingTaskTexts
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingCountsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingSeriesInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form fields of a rearing series as typed (RS-01, RS-05). */
data class RearingForm(
    val name: String = "",
    val graftDate: LocalDate,
    val breederQueenId: UUID? = null,
    val breederText: String = "",
    val starterId: UUID? = null,
    val finisherId: UUID? = null,
    val grafted: String = "",
    /** RS-12: the later counts, which a saved series takes. */
    val accepted: String = "",
    val capped: String = "",
    val hatched: String = "",
    val laying: String = "",
    val notes: String = "",
    /** RS-27. */
    val stationId: UUID? = null,
    val steps: List<RearingStepPlan> = RearingStep.table(),
)

enum class RearingField { NAME, BREEDER, STARTER, FINISHER, GRAFTED, ACCEPTED, CAPPED, HATCHED, LAYING, STEPS, STATION }

/** RS-05: a step as the form shows it, with its calculated date; null without a day at the mating station (RS-29). */
data class StepRow(val step: RearingStep, val day: Int, val on: Boolean, val date: LocalDate?)

/** RS-27: a mating station that can be named; a [deleted] one only by the series that already names it. */
data class StationOption(val id: UUID, val name: String, val deleted: Boolean = false)

data class QueenOption(val id: UUID, val year: Int?, val number: String?, val deleted: Boolean = false)

data class RearingEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: RearingForm,
    val loading: Boolean = true,
    /** The own queens, active first, and the deleted one a saved series names. */
    val queens: List<QueenOption> = emptyList(),
    /** RS-01: the active colonies, and those a saved series names that are no longer active or deleted. */
    val colonies: List<SeriesColony> = emptyList(),
    /** RS-27: the mating stations by name, and the deleted one a saved series names. */
    val stations: List<StationOption> = emptyList(),
    /** RS-27: the live mating station chosen in the form. */
    val station: MatingStation? = null,
    /** RS-28: the day the nucs of a saved series were brought, once that task is done. */
    val broughtOn: LocalDate? = null,
    /** RS-10: about the starter and finisher chosen in the form. */
    val hints: List<SeriesHint> = emptyList(),
    /** RS-11: why the colony of the chosen breeder queen is excluded from breeding. */
    val exclusion: BreedingExclusion? = null,
    /** RS-16: the laying mating nucs of a series that has nucs; the number is not typed then. */
    val layingNucs: Int? = null,
    val errors: Map<RearingField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** RS-07: how many tasks the change moved, shown before the form closes. */
    val changedTasks: Int? = null,
    val closed: Boolean = false,
) {
    private val stationDays: StationDays?
        get() = station?.let { StationSchedule.days(it, form.graftDate, form.steps, broughtOn) }

    /** RS-05: the steps of a new series; the station steps only come with a mating station (RS-27), placed on its days (RS-28). */
    val steps: List<StepRow>
        get() {
            val days = stationDays
            return form.steps.filter { form.stationId != null || !it.step.atStation }
                .map { StepRow(it.step, it.day, it.on, RearingSchedule.dateOf(form.graftDate, form.steps, it.step, days)) }
        }

    /** RS-29. */
    val stationNotice: StationNotice? get() = stationNotice(form.steps, stationDays)
}

/** RS-01, RS-05 to RS-08: creates a series when [id] is null, otherwise edits or deletes it. */
@HiltViewModel(assistedFactory = RearingEditViewModel.Factory::class)
class RearingEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val rearing: RearingRepository,
    queens: QueenRepository,
    colonies: ColonyRepository,
    treatments: TreatmentRepository,
    stations: MatingStationRepository,
    private val settings: SettingsRepository,
    private val texts: RearingTaskTexts,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): RearingEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()
    private val _state = MutableStateFlow(RearingEditState(isNew = id == null, today = today, form = RearingForm(graftDate = today)))
    val state: StateFlow<RearingEditState> = _state.asStateFlow()

    /** The series the proposed name counts. */
    private var others: List<RearingSeries> = emptyList()
    private var nameTyped = false
    private var saved: RearingSeries? = null

    /** What the hints are found in (RS-10, RS-11). */
    private var records: RearingReferences? = null
    private var allTreatments: List<Treatment> = emptyList()
    private var assignments: List<QueenAssignment> = emptyList()
    private var allStations: List<MatingStation> = emptyList()

    init {
        viewModelScope.launch {
            others = rearing.observeSeries().first()
            val series = id?.let { rearing.observeSeries(it).first() }
            saved = series
            val layingNucs = series?.let { one ->
                val cells = rearing.observeCells(one.meta.id).first()
                cells.takeIf { it.isNotEmpty() }?.let { RearingFigures.withNucs(one, it).laying }
            }
            val form = when {
                series != null -> series.toForm()
                else -> RearingForm(name = RearingSchedule.proposedName(others, today.year), graftDate = today, steps = RearingSchedule.stepsForNew(others))
            }
            val names = colonies.observeDisplayNames().first()
            val all = colonies.observeAll().first()
            val kept = listOfNotNull(series?.starterColonyId, series?.finisherColonyId).toSet()
            // LO-07: by display name in natural order, colonies without one last.
            val offered = all.filter { it.status == ColonyStatus.ACTIVE || it.meta.id in kept }
                .map { SeriesColony(it.meta.id, names[it.meta.id], deleted = false) }
                .sortedWith(compareBy(nullsLast(NaturalOrder)) { it.name })
            val gone = kept.filter { id -> all.none { it.meta.id == id } }.map { SeriesColony(it, null, deleted = true) }
            val queenList = queens.observeAll().first()
            val queenOptions = queenList.sortedBy { it.status != QueenStatus.ACTIVE }.map { QueenOption(it.meta.id, it.year, it.studbookNumber) }
            val goneQueen = series?.breederQueenId?.takeIf { id -> queenList.none { it.meta.id == id } }
                ?.let { QueenOption(it, null, null, deleted = true) }
            allStations = stations.observeAll().first()
            val goneStation = series?.matingStationId?.takeIf { id -> allStations.none { it.meta.id == id } }
                ?.let { StationOption(it, series.matingStationName.orEmpty(), deleted = true) }
            val broughtOn = series?.let { one -> rearing.observeTasks(one.meta.id).first() }
                ?.firstOrNull { it.rearingStep == RearingStep.TO_STATION && it.doneAt != null }?.dueDate
            records = RearingReferences(queenList, all, names)
            allTreatments = treatments.observeAll().first()
            assignments = queens.observeAssignments().first()
            _state.update {
                it.copy(
                    loading = false,
                    form = form,
                    layingNucs = layingNucs,
                    colonies = offered + gone,
                    queens = queenOptions + listOfNotNull(goneQueen),
                    stations = allStations.map { station -> StationOption(station.meta.id, station.name) } + listOfNotNull(goneStation),
                    broughtOn = broughtOn,
                    closed = id != null && series == null,
                ).withHints()
            }
        }
    }

    fun update(new: RearingForm) = _state.update { state ->
        val old = state.form
        var form = new
        if (new.name != old.name) nameTyped = true
        // RS-01: the proposal counts the series of the year of grafting.
        if (state.isNew && !nameTyped && new.graftDate.year != old.graftDate.year) {
            form = form.copy(name = RearingSchedule.proposedName(others, new.graftDate.year))
        }
        // RS-01: an own queen or a text, not both: the one chosen last stays.
        if (new.breederQueenId != old.breederQueenId && new.breederQueenId != null) form = form.copy(breederText = "")
        if (new.breederText != old.breederText && new.breederText.isNotBlank()) form = form.copy(breederQueenId = null)
        // RS-27: naming a station switches its steps on, naming none switches them off; the eggs stay as they are.
        if ((new.stationId == null) != (old.stationId == null)) {
            form = form.copy(steps = RearingSchedule.stationSteps(form.steps, named = new.stationId != null))
        }
        state.copy(form = form, errors = emptyMap()).withHints()
    }

    /** RS-05: switches a step on or off and changes its day. */
    fun setStep(step: RearingStep, day: Int, on: Boolean) = _state.update { state ->
        val steps = state.form.steps.map { if (it.step == step) RearingStepPlan(step, day, on) else it }
        state.copy(form = state.form.copy(steps = steps), errors = emptyMap()).withHints()
    }

    private fun RearingEditState.withHints(): RearingEditState {
        val records = records ?: return this
        return copy(
            station = allStations.find { it.meta.id == form.stationId },
            hints = records.hints(form.graftDate, form.steps, form.starterId, form.finisherId, allTreatments),
            exclusion = form.breederQueenId?.let { records.exclusionOfQueen(it, assignments) },
        )
    }

    fun save() {
        val form = _state.value.form
        val errors = mutableMapOf<RearingField, ValidationError>()
        fun number(field: RearingField, text: String): Int? = when (val parsed = parseWholeNumber(text)) {
            is Validated.Valid -> parsed.value
            is Validated.Invalid -> null.also { errors[field] = parsed.errors.first() }
        }
        val grafted = number(RearingField.GRAFTED, form.grafted)
        val counts = RearingCountsInput(
            accepted = number(RearingField.ACCEPTED, form.accepted),
            capped = number(RearingField.CAPPED, form.capped),
            hatched = number(RearingField.HATCHED, form.hatched),
            laying = if (_state.value.layingNucs == null) number(RearingField.LAYING, form.laying) else null,
        )
        if (errors.isNotEmpty()) return _state.update { it.copy(errors = errors) }
        val input = RearingSeriesInput(
            name = form.name, graftDate = form.graftDate, breederQueenId = form.breederQueenId, breederText = form.breederText,
            starterColonyId = form.starterId, finisherColonyId = form.finisherId, grafted = grafted, notes = form.notes, steps = form.steps,
            // RS-12: a new series has no later counts yet.
            counts = counts.takeIf { id != null },
            matingStationId = form.stationId,
        )
        viewModelScope.launch {
            if (id == null) create(input) else change(id, input)
        }
    }

    private suspend fun create(input: RearingSeriesInput) {
        val result = rearing.create(RearingSeriesRequest(input, texts, settings.myPerson.first()))
        _state.update {
            when (result) {
                is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
            }
        }
    }

    private suspend fun change(id: UUID, input: RearingSeriesInput) {
        val before = saved
        val result = rearing.update(id, RearingSeriesRequest(input, texts, settings.myPerson.first()))
        _state.update {
            when (result) {
                is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                is WriteResult.Saved -> {
                    // RS-07: the app says how many tasks it changed.
                    val count = result.value.changedTasks
                    val after = result.value.series
                    val moves = before != null &&
                        (before.graftDate != after.graftDate || before.starterColonyId != after.starterColonyId ||
                            before.finisherColonyId != after.finisherColonyId || before.matingStationId != after.matingStationId)
                    if (moves) it.copy(errors = emptyMap(), changedTasks = count) else it.copy(errors = emptyMap(), closed = true)
                }
                WriteResult.NotFound -> it.copy(closed = true)
            }
        }
    }

    fun acknowledgeChanges() = _state.update { it.copy(changedTasks = null, closed = true) }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            rearing.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun RearingSeries.toForm() = RearingForm(
    name = name, graftDate = graftDate, breederQueenId = breederQueenId, breederText = breederText.orEmpty(), starterId = starterColonyId,
    finisherId = finisherColonyId, grafted = grafted?.toString().orEmpty(), accepted = accepted?.toString().orEmpty(),
    capped = capped?.toString().orEmpty(), hatched = hatched?.toString().orEmpty(), laying = laying?.toString().orEmpty(), notes = notes.orEmpty(),
    stationId = matingStationId, steps = steps,
)

private fun Set<ValidationError>.toFieldErrors(): Map<RearingField, ValidationError> = buildMap {
    for (error in this@toFieldErrors) {
        when (error) {
            ValidationError.REARING_NAME_MISSING, ValidationError.REARING_NAME_TOO_LONG -> put(RearingField.NAME, error)
            ValidationError.REARING_BREEDER_BOTH, ValidationError.REARING_BREEDER_TOO_LONG, ValidationError.QUEEN_NOT_FOUND -> put(RearingField.BREEDER, error)
            ValidationError.REARING_STARTER_NOT_ACTIVE -> put(RearingField.STARTER, error)
            ValidationError.REARING_FINISHER_NOT_ACTIVE -> put(RearingField.FINISHER, error)
            ValidationError.REARING_GRAFTED_OUT_OF_RANGE -> put(RearingField.GRAFTED, error)
            ValidationError.REARING_ACCEPTED_OUT_OF_RANGE -> put(RearingField.ACCEPTED, error)
            ValidationError.REARING_CAPPED_OUT_OF_RANGE -> put(RearingField.CAPPED, error)
            ValidationError.REARING_HATCHED_OUT_OF_RANGE -> put(RearingField.HATCHED, error)
            ValidationError.REARING_LAYING_OUT_OF_RANGE -> put(RearingField.LAYING, error)
            ValidationError.REARING_DAY_OUT_OF_RANGE -> put(RearingField.STEPS, error)
            ValidationError.REARING_STATION_MISSING -> put(RearingField.STATION, error)
            else -> Unit
        }
    }
}
