package de.oswaldpitscheider.hivedirector.feature.formation

import de.oswaldpitscheider.hivedirector.core.model.calculation.seriesNames
import de.oswaldpitscheider.hivedirector.core.model.HivesInRearing
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.ViewMode
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.ColonyApiaries
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypes
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyMergeRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.FormationHive
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.MergeQueen
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.FormationFollowUp
import de.oswaldpitscheider.hivedirector.core.model.calculation.FormationFollowUps
import kotlinx.coroutines.flow.first
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyFormationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** CF-05: the new colony goes into a hive that exists or into a new one. */
enum class HiveMode { EXISTING, NEW }

enum class FormationField { DATE, STAYING, MOTHER, FRAMES, SOURCE, HIVE, HIVE_NUMBER, QUEEN, NEW_QUEEN, SERIES }

/** The form fields of a colony formation as typed (CF-04 to CF-06). */
data class FormationForm(
    val kind: FormationKind = FormationKind.BROOD_SPLIT,
    val date: LocalDate? = null,
    /** For a merge the colony merged in; the mother colony of the other kinds. */
    val motherId: UUID? = null,
    /** CF-08: the colony that stays in a merge. */
    val stayingId: UUID? = null,
    /** CF-08: which queen continues in a merge. */
    val mergeQueen: MergeQueen = MergeQueen.OF_STAYING,
    val broodFrames: String = "",
    val foodFrames: String = "",
    val source: String = "",
    val colonyName: String = "",
    val hiveMode: HiveMode = HiveMode.NEW,
    val hiveId: UUID? = null,
    val newHiveNumber: String = "",
    val newHiveType: HiveTypeChoice = HiveTypeChoice.None,
    val newHiveApiaryId: UUID? = null,
    val queenGiven: QueenGiven = QueenGiven.NONE,
    val queenId: UUID? = null,
    /** CF-06: a queen made in the same step from year and number. */
    val newQueen: Boolean = false,
    val newQueenYear: String = "",
    val newQueenNumber: String = "",
    /** RS-32: the rearing series of the queen cell. */
    val rearingSeriesId: UUID? = null,
    val notes: String = "",
    /** CF-14: tasks that follow the formation. */
    val followUps: Boolean = true,
)

data class ColonyChoice(val id: UUID, val name: String)
/** [matingNucOf] names the running series the hive is a mating nuc of; it can still be chosen (RS-33). */
data class HiveChoice(val id: UUID, val name: String, val matingNucOf: String? = null)
data class ApiaryChoice(val id: UUID, val name: String)
data class QueenChoice(val id: UUID, val year: Int?, val number: String?)
data class SeriesChoice(val id: UUID, val name: String, val graftDate: LocalDate)

data class FormationState(
    val today: LocalDate,
    val form: FormationForm,
    /** CF-04: the active colonies, for the mother colony. */
    val mothers: List<ColonyChoice> = emptyList(),
    /** CF-05: the hives without an open placement. */
    val freeHives: List<HiveChoice> = emptyList(),
    val hiveTypes: List<HiveTypeChoice> = emptyList(),
    val apiaries: List<ApiaryChoice> = emptyList(),
    /** CF-06: the active queens without an open assignment. */
    val freeQueens: List<QueenChoice> = emptyList(),
    /** CF-08: the queen heading each colony, by colony. */
    val colonyQueens: Map<UUID, QueenChoice> = emptyMap(),
    val errors: Map<FormationField, ValidationError> = emptyMap(),
    val closed: Boolean = false,
    /** RS-32: the rearing series, newest day of grafting first; none in the simplified view (RS-20). */
    val series: List<SeriesChoice> = emptyList(),
) {
    private val kind: FormationKind get() = form.kind

    /** CF-04: the purchase and the package have no mother colony. */
    val asksMother: Boolean get() = kind != FormationKind.PURCHASED && kind != FormationKind.PACKAGE

    val requiresMother: Boolean get() = kind.isSplit || kind == FormationKind.MERGE

    val asksFrames: Boolean get() = kind.isSplit

    val asksSource: Boolean get() = kind == FormationKind.PURCHASED || kind == FormationKind.PACKAGE

    /** CF-08: a merge forms no colony, so it asks for no hive, no queen to give and no name. */
    val isMerge: Boolean get() = kind == FormationKind.MERGE

    val asksHive: Boolean get() = !isMerge

    val asksQueen: Boolean get() = !isMerge

    /** RS-32: a queen cell can name a rearing series. */
    val asksSeries: Boolean get() = asksQueen && form.queenGiven == QueenGiven.CELL && series.isNotEmpty()

    val asksName: Boolean get() = !isMerge

    /** CF-08: the active colonies, for the colony that stays and the colony merged in. */
    val mergeable: List<ColonyChoice> get() = mothers

    val stayingQueen: QueenChoice? get() = form.stayingId?.let(colonyQueens::get)

    val mergedQueen: QueenChoice? get() = form.motherId?.let(colonyQueens::get)

    /** CF-08: the queen is asked only when both colonies have one. */
    val asksMergeQueen: Boolean get() = isMerge && stayingQueen != null && mergedQueen != null
}

/** CF-02, CF-04 to CF-06: forms a colony; [motherId] is the colony the form was opened from, or null. */
@HiltViewModel(assistedFactory = FormationEditViewModel.Factory::class)
class FormationEditViewModel @AssistedInject constructor(
    @Assisted private val motherId: UUID?,
    private val formations: ColonyFormationRepository,
    colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
    ownTypes: OwnHiveTypeRepository,
    typeSettings: HiveTypeSettingRepository,
    queens: QueenRepository,
    settings: SettingsRepository,
    private val titles: FollowUpTitles,
    inRearing: HivesInRearing,
    rearing: RearingRepository,
    view: ViewMode,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(motherId: UUID?): FormationEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(FormationState(today, FormationForm(date = today, motherId = motherId, stayingId = motherId, newHiveType = defaultType(FormationKind.BROOD_SPLIT))))
    val state: StateFlow<FormationState> = _state.asStateFlow()

    /** The new hive keeps what the beekeeper chose; only what was never chosen follows the kind and the mother colony. */
    private var typeChosen = false
    private var apiaryChosen = false
    private var apiaryOfColony: Map<UUID, UUID> = emptyMap()
    private val myPerson = settings.myPerson

    init {
        viewModelScope.launch {
            val hivesAndNucs = combine(hives.observeAll(), inRearing.observe(), ::Pair)
            combine(colonies.observeAll(), colonies.observeDisplayNames(), colonies.observeOpenPlacements(), hivesAndNucs, apiaries.observeAll()) { colonyList, names, open, (hiveList, nucs), apiaryList ->
                apiaryOfColony = ColonyApiaries.of(open, hiveList)
                _state.update { s ->
                    val form = if (!apiaryChosen && s.form.newHiveApiaryId == null) s.form.copy(newHiveApiaryId = s.form.motherId?.let(apiaryOfColony::get)) else s.form
                    s.copy(
                        form = form,
                        mothers = colonyList.filter { it.status == ColonyStatus.ACTIVE }.map { ColonyChoice(it.meta.id, names[it.meta.id] ?: it.name.orEmpty()) },
                        freeHives = hiveList.filter { it.status == HiveStatus.ACTIVE && Placements.currentColony(it.meta.id, open) == null }.map { HiveChoice(it.meta.id, it.displayName, nucs[it.meta.id].seriesNames()) },
                        apiaries = apiaryList.map { ApiaryChoice(it.meta.id, it.name) },
                    )
                }
            }.collect { }
        }
        viewModelScope.launch {
            combine(ownTypes.observeAll(), typeSettings.observeAll()) { own, settings -> HiveTypes.choices(own, settings) }.collect { choices ->
                _state.update { it.copy(hiveTypes = choices) }
            }
        }
        viewModelScope.launch {
            combine(queens.observeAll(), queens.observeAssignments()) { queenList, assignments ->
                val free = queenList.filter { queen -> queen.status == QueenStatus.ACTIVE && assignments.none { it.queenId == queen.meta.id && it.to == null && !it.meta.isDeleted } }
                    .map { QueenChoice(it.meta.id, it.year, it.studbookNumber) }
                val byId = queenList.associateBy { it.meta.id }
                val heading = Queens.currentByColony(assignments).mapNotNull { (colonyId, assignment) ->
                    byId[assignment.queenId]?.let { colonyId to QueenChoice(it.meta.id, it.year, it.studbookNumber) }
                }.toMap()
                free to heading
            }.collect { (free, heading) -> _state.update { withMergeQueen(it.copy(freeQueens = free, colonyQueens = heading)) } }
        }
    }

    init {
        viewModelScope.launch {
            combine(rearing.observeSeries(), view.extended) { all, extended ->
                if (extended) all.map { SeriesChoice(it.meta.id, it.name, it.graftDate) } else emptyList()
            }.collect { choices -> _state.update { it.copy(series = choices) } }
        }
    }

    fun update(new: FormationForm) = _state.update { s ->
        val old = s.form
        if (new.newHiveType != old.newHiveType) typeChosen = true
        if (new.newHiveApiaryId != old.newHiveApiaryId) apiaryChosen = true
        var form = new
        if (new.kind != old.kind && !typeChosen) form = form.copy(newHiveType = defaultType(new.kind))
        if (new.motherId != old.motherId && !apiaryChosen) form = form.copy(newHiveApiaryId = new.motherId?.let(apiaryOfColony::get))
        // CF-08: the colony cannot be merged into itself, so a merge starts without the colony it was opened from as the merged one.
        if (new.kind == FormationKind.MERGE && old.kind != FormationKind.MERGE && form.motherId == form.stayingId) form = form.copy(motherId = null)
        withMergeQueen(s.copy(form = form, errors = emptyMap()))
    }

    /** CF-08: when only one of the two colonies has a queen, hers continues. */
    private fun withMergeQueen(state: FormationState): FormationState {
        val staying = state.stayingQueen
        val merged = state.mergedQueen
        val choice = when {
            staying == null && merged != null -> MergeQueen.OF_MERGED
            staying != null && merged == null -> MergeQueen.OF_STAYING
            else -> state.form.mergeQueen
        }
        return if (choice == state.form.mergeQueen) state else state.copy(form = state.form.copy(mergeQueen = choice))
    }

    fun save() {
        val s = _state.value
        val form = s.form
        if (s.isMerge) return merge(s)
        val errors = linkedMapOf<FormationField, ValidationError>()
        if (form.date == null) errors[FormationField.DATE] = ValidationError.DATE_IN_FUTURE
        val brood = frames(form.broodFrames, s.asksFrames, errors)
        val food = frames(form.foodFrames, s.asksFrames, errors)
        when (form.hiveMode) {
            HiveMode.EXISTING -> if (form.hiveId == null) errors[FormationField.HIVE] = ValidationError.FORMATION_HIVE_MISSING
            HiveMode.NEW -> if (form.newHiveNumber.isBlank()) errors[FormationField.HIVE_NUMBER] = ValidationError.HIVE_NUMBER_MISSING
        }
        val newQueen = if (form.queenGiven == QueenGiven.QUEEN && form.newQueen) newQueenOf(form, errors) else null
        if (form.queenGiven == QueenGiven.QUEEN && !form.newQueen && form.queenId == null) errors[FormationField.QUEEN] = ValidationError.FORMATION_QUEEN_MISSING
        if (errors.isNotEmpty()) return _state.update { it.copy(errors = errors) }
        val request = ColonyFormationRequest(
            formation = ColonyFormationInput(
                kind = form.kind,
                date = checkNotNull(form.date),
                motherColonyId = form.motherId.takeIf { s.asksMother },
                broodFrames = brood,
                foodFrames = food,
                queenGiven = form.queenGiven,
                queenId = form.queenId.takeIf { form.queenGiven == QueenGiven.QUEEN && !form.newQueen },
                source = form.source.takeIf { s.asksSource },
                notes = form.notes,
                rearingSeriesId = form.rearingSeriesId.takeIf { s.asksSeries },
            ),
            colonyName = form.colonyName,
            hive = when (form.hiveMode) {
                HiveMode.EXISTING -> FormationHive.Existing(checkNotNull(form.hiveId))
                HiveMode.NEW -> FormationHive.New(newHive(form))
            },
            newQueen = newQueen,
        )
        viewModelScope.launch {
            val result = formations.form(request.copy(followUps = followUpsOf(form, colonyLabel(s), request.formation.kind, form.queenGiven)))
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    /** CF-08: merges the colony merged in into the colony that stays. */
    private fun merge(s: FormationState) {
        val form = s.form
        val errors = linkedMapOf<FormationField, ValidationError>()
        if (form.date == null) errors[FormationField.DATE] = ValidationError.DATE_IN_FUTURE
        if (form.stayingId == null) errors[FormationField.STAYING] = ValidationError.FORMATION_MOTHER_MISSING
        if (errors.isNotEmpty()) return _state.update { it.copy(errors = errors) }
        val request = ColonyMergeRequest(
            ColonyFormationInput(FormationKind.MERGE, checkNotNull(form.date), form.motherId, notes = form.notes),
            checkNotNull(form.stayingId),
            form.mergeQueen,
        )
        viewModelScope.launch {
            val staying = s.mergeable.firstOrNull { it.id == form.stayingId }?.name.orEmpty()
            val result = formations.merge(request.copy(followUps = followUpsOf(form, staying, FormationKind.MERGE, QueenGiven.NONE)))
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    /** CF-14: the name of the new colony: its name, else the hive it goes into. */
    private fun colonyLabel(s: FormationState): String {
        val form = s.form
        return form.colonyName.trim().ifEmpty {
            when (form.hiveMode) {
                HiveMode.NEW -> form.newHiveNumber.trim()
                HiveMode.EXISTING -> s.freeHives.firstOrNull { it.id == form.hiveId }?.name.orEmpty()
            }
        }
    }

    /** CF-14: the tasks of the kind, due after the date, for the person of this device. */
    private suspend fun followUpsOf(form: FormationForm, colony: String, kind: FormationKind, given: QueenGiven): List<FormationFollowUp> {
        if (!form.followUps) return emptyList()
        val date = form.date ?: return emptyList()
        val person = myPerson.first()
        return FormationFollowUps.of(kind, given).map { FormationFollowUp(titles.of(it.task, colony), date.plusDays(it.days.toLong()), person) }
    }

    /** CF-04: the combs of a split, 0 to 30; blank is no number, an invalid text is shown at the field. */
    private fun frames(text: String, asked: Boolean, errors: MutableMap<FormationField, ValidationError>): Int? {
        if (!asked) return null
        return when (val parsed = parseWholeNumber(text)) {
            is Validated.Valid -> parsed.value
            is Validated.Invalid -> {
                errors[FormationField.FRAMES] = parsed.errors.first()
                null
            }
        }
    }

    private fun newQueenOf(form: FormationForm, errors: MutableMap<FormationField, ValidationError>): QueenInput? {
        val year = when (val parsed = parseWholeNumber(form.newQueenYear)) {
            is Validated.Valid -> parsed.value
            is Validated.Invalid -> {
                errors[FormationField.NEW_QUEEN] = parsed.errors.first()
                return null
            }
        }
        return QueenInput(year = year, studbookNumber = form.newQueenNumber.ifBlank { null })
    }

    /** CF-05: a predefined type or an own type, or none. */
    private fun newHive(form: FormationForm): HiveInput {
        val choice = form.newHiveType
        return HiveInput(
            number = form.newHiveNumber,
            apiaryId = form.newHiveApiaryId,
            type = (choice as? HiveTypeChoice.Predefined)?.type,
            ownTypeId = (choice as? HiveTypeChoice.Own)?.id,
        )
    }

    private companion object {
        /** CF-05: a split starts in a nucleus box, the other kinds without a type. */
        fun defaultType(kind: FormationKind): HiveTypeChoice =
            if (kind.isSplit) HiveTypeChoice.Predefined(HiveType.NUCLEUS_BOX) else HiveTypeChoice.None
    }
}

private fun Set<ValidationError>.toFieldErrors(): Map<FormationField, ValidationError> = buildMap {
    for (error in this@toFieldErrors) {
        run {
        when (error) {
            ValidationError.DATE_IN_FUTURE -> put(FormationField.DATE, error)
            ValidationError.REARING_SERIES_MISSING -> put(FormationField.SERIES, error)
            ValidationError.FORMATION_MOTHER_MISSING, ValidationError.COLONY_NOT_FOUND, ValidationError.FORMATION_MERGE_SAME_COLONY, ValidationError.COLONY_NOT_ACTIVE ->
                put(FormationField.MOTHER, error)
            ValidationError.FORMATION_FRAMES_OUT_OF_RANGE -> put(FormationField.FRAMES, error)
            ValidationError.FORMATION_SOURCE_TOO_LONG -> put(FormationField.SOURCE, error)
            ValidationError.HIVE_NUMBER_MISSING, ValidationError.HIVE_NUMBER_TOO_LONG, ValidationError.HIVE_NUMBER_CONTAINS_PIPE, ValidationError.HIVE_NUMBER_TAKEN ->
                put(FormationField.HIVE_NUMBER, error)
            ValidationError.HIVE_OCCUPIED, ValidationError.HIVE_RETIRED, ValidationError.HIVE_NOT_FOUND, ValidationError.FORMATION_HIVE_MISSING, ValidationError.PLACEMENT_OVERLAPS ->
                put(FormationField.HIVE, error)
            ValidationError.FORMATION_QUEEN_MISSING, ValidationError.QUEEN_NOT_FOUND, ValidationError.QUEEN_ALREADY_ASSIGNED -> put(FormationField.QUEEN, error)
            ValidationError.QUEEN_YEAR_OUT_OF_RANGE, ValidationError.QUEEN_YEAR_OR_NUMBER_MISSING, ValidationError.QUEEN_NUMBER_TAKEN, ValidationError.QUEEN_NUMBER_TOO_LONG ->
                put(FormationField.NEW_QUEEN, error)
            else -> Unit
        }
        }
    }
}
