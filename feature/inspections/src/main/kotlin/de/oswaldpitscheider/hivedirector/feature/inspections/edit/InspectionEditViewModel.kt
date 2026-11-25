package de.oswaldpitscheider.hivedirector.feature.inspections.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.CapturedPhotos
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import de.oswaldpitscheider.hivedirector.core.ui.attachment.AttachmentBlockController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form fields as typed or picked. Null means "not assessed" (IN-01, IN-03). */
data class InspectionForm(
    val date: LocalDate,
    val strength: Int? = null,
    val broodFrames: String = "",
    val eggsSeen: Boolean? = null,
    val openBroodSeen: Boolean? = null,
    val cappedBroodSeen: Boolean? = null,
    val queenSeen: Boolean? = null,
    val queenCells: QueenCells? = null,
    val queenlessSuspected: Boolean? = null,
    val foodStores: Int? = null,
    /** BT-01: half points, 2 to 8; null is not assessed. */
    val gentleness: Int? = null,
    val calmness: Int? = null,
    val swarmTendency: Int? = null,
    val notes: String = "",
    /** WA-02: who inspected. */
    val personId: UUID? = null,
)

/** Fields that can show an error message. */
enum class InspectionField { DATE, STRENGTH, BROOD_FRAMES, FOOD_STORES }

data class InspectionEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: InspectionForm,
    val loading: Boolean = false,
    /** LO-08: the display name; null without a name and a hive. */
    val colonyName: String? = null,
    val errors: Map<InspectionField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the inspection no longer exists. */
    val closed: Boolean = false,
    /** Everyone, in natural order; [persons] are the ones offered. */
    val people: List<Person> = emptyList(),
    /** TP-12: the inspection templates to fill the form from, in their order. */
    val templates: List<Template> = emptyList(),
) {
    /** WA-02: "nobody" first, then the active people and the inspection's own person. */
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, form.personId)
}

/** Records a new inspection of [colonyId] when [id] is null, otherwise edits it (IN-01–07, IN-11). */
@HiltViewModel(assistedFactory = InspectionEditViewModel.Factory::class)
class InspectionEditViewModel @AssistedInject constructor(
    @Assisted("colonyId") private val colonyId: UUID,
    @Assisted("id") private val id: UUID?,
    private val inspections: InspectionRepository,
    templates: TemplateRepository,
    colonies: ColonyRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    photoAdder: AttachmentAdder,
    attachments: AttachmentRepository,
    files: AttachmentFiles,
    sync: SyncService,
    captured: CapturedPhotos,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("colonyId") colonyId: UUID, @Assisted("id") id: UUID?): InspectionEditViewModel
    }

    companion object {
        /** IN-05: every value, or empty for "not assessed". */
        val QUEEN_CELL_OPTIONS: List<QueenCells?> = listOf(null) + QueenCells.entries
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(
        // IN-02: a new inspection starts with today's date.
        InspectionEditState(isNew = id == null, today = today, form = InspectionForm(date = today), loading = id != null),
    )
    val state: StateFlow<InspectionEditState> = _state.asStateFlow()

    /** PH-01, PH-02: the photos of the inspection, up to ten; kept as pending while the inspection is new. */
    val photos = AttachmentBlockController(
        AttachmentKind.PHOTO, Attachment.MAX_PHOTOS_PER_INSPECTION, viewModelScope, photoAdder, files, sync, captured,
    ) { attachments.observePhotos(it) }.also { controller -> id?.let(controller::owner) }

    private var closeAfterHint = false

    init {
        viewModelScope.launch {
            colonies.observeDisplayNames().first()[colonyId].let { name -> _state.update { it.copy(colonyName = name) } }
        }
        viewModelScope.launch {
            persons.observeAll().collect { people -> _state.update { it.copy(people = people) } }
        }
        viewModelScope.launch {
            templates.observeAll().collect { all ->
                _state.update { it.copy(templates = all.filter { template -> template.content is TemplateContent.Inspection }) }
            }
        }
        if (id == null) {
            // WA-02: a new inspection gets the person using this device.
            viewModelScope.launch {
                val me = settings.myPerson.first()
                _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
            }
        }
        if (id != null) {
            viewModelScope.launch {
                val inspection = inspections.observe(id).first()
                _state.update {
                    if (inspection == null) {
                        it.copy(loading = false, closed = true)
                    } else {
                        it.copy(loading = false, form = inspection.toForm())
                    }
                }
            }
        }
    }

    fun update(form: InspectionForm) = _state.update { it.copy(form = form) }

    /** TP-12: sets the values of [template] in the fields that are still empty and leaves the others as entered. */
    fun fillFrom(template: Template) {
        val content = template.content as? TemplateContent.Inspection ?: return
        _state.update { it.copy(form = it.form.filledFrom(content)) }
    }

    /** IN-03: picking the chosen value again sets it back to "not assessed". */
    fun pickStrength(value: Int) = _state.update { it.copy(form = it.form.copy(strength = value.unlessEqual(it.form.strength))) }

    fun pickFoodStores(value: Int) = _state.update { it.copy(form = it.form.copy(foodStores = value.unlessEqual(it.form.foodStores))) }

    /** AT-07: the hint was read; an inspection saved with its first photos closes now. */
    fun dismissHint() {
        photos.dismissHint()
        _state.update { it.copy(closed = closeAfterHint || it.closed) }
    }

    fun save() {
        val form = _state.value.form
        val broodFrames = parseWholeNumber(form.broodFrames)
        if (broodFrames is Validated.Invalid) {
            _state.update { it.copy(errors = mapOf(InspectionField.BROOD_FRAMES to ValidationError.NUMBER_INVALID_FORMAT)) }
            return
        }
        val input = InspectionInput(
            colonyId = colonyId,
            date = form.date,
            strength = form.strength,
            broodFrames = (broodFrames as Validated.Valid).value,
            eggsSeen = form.eggsSeen,
            openBroodSeen = form.openBroodSeen,
            cappedBroodSeen = form.cappedBroodSeen,
            queenSeen = form.queenSeen,
            queenCells = form.queenCells,
            queenlessSuspected = form.queenlessSuspected,
            foodStores = form.foodStores,
            gentleness = form.gentleness,
            calmness = form.calmness,
            swarmTendency = form.swarmTendency,
            notes = form.notes,
            personId = form.personId,
        )
        viewModelScope.launch {
            val result = if (id == null) inspections.create(input) else inspections.update(id, input)
            if (result is WriteResult.Saved && id == null) {
                // PH-01: the photos kept for a new inspection are attached now that it exists.
                photos.attachPending(result.value.meta.id)
            }
            // AT-07: with the hint to read, the form closes only after it.
            closeAfterHint = photos.state.value.noSyncHint
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved -> it.copy(errors = emptyMap(), closed = !closeAfterHint)
                    WriteResult.NotFound -> it.copy(closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            inspections.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

/** TP-12: the values of [content] where the form is still empty; what was entered stays. */
private fun InspectionForm.filledFrom(content: TemplateContent.Inspection) = copy(
    strength = strength ?: content.strength?.value,
    broodFrames = broodFrames.ifBlank { content.broodFrames?.toString().orEmpty() },
    eggsSeen = eggsSeen ?: content.eggsSeen,
    openBroodSeen = openBroodSeen ?: content.openBroodSeen,
    cappedBroodSeen = cappedBroodSeen ?: content.cappedBroodSeen,
    queenSeen = queenSeen ?: content.queenSeen,
    queenCells = queenCells ?: content.queenCells,
    queenlessSuspected = queenlessSuspected ?: content.queenlessSuspected,
    foodStores = foodStores ?: content.foodStores?.value,
    gentleness = gentleness ?: content.gentleness?.halves,
    calmness = calmness ?: content.calmness?.halves,
    swarmTendency = swarmTendency ?: content.swarmTendency?.halves,
    notes = notes.ifBlank { content.notes.orEmpty() },
)

private fun Int.unlessEqual(current: Int?): Int? = if (this == current) null else this

private fun Inspection.toForm() = InspectionForm(
    date = date,
    strength = strength?.value,
    broodFrames = broodFrames?.toString().orEmpty(),
    eggsSeen = eggsSeen,
    openBroodSeen = openBroodSeen,
    cappedBroodSeen = cappedBroodSeen,
    queenSeen = queenSeen,
    queenCells = queenCells,
    queenlessSuspected = queenlessSuspected,
    foodStores = foodStores?.value,
    gentleness = gentleness?.halves,
    calmness = calmness?.halves,
    swarmTendency = swarmTendency?.halves,
    notes = notes.orEmpty(),
    personId = personId,
)

private fun Set<ValidationError>.toFieldErrors(): Map<InspectionField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): InspectionField? = when (this) {
    ValidationError.DATE_IN_FUTURE -> InspectionField.DATE
    ValidationError.STRENGTH_OUT_OF_RANGE -> InspectionField.STRENGTH
    ValidationError.BROOD_FRAMES_OUT_OF_RANGE -> InspectionField.BROOD_FRAMES
    ValidationError.FOOD_STORES_OUT_OF_RANGE -> InspectionField.FOOD_STORES
    else -> null
}
