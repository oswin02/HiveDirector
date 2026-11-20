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
import de.oswaldpitscheider.hivedirector.core.model.attachment.AddResult
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentAdder
import de.oswaldpitscheider.hivedirector.core.model.attachment.AttachmentFileState
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentFiles
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncService
import kotlinx.coroutines.flow.combine
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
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
    /** IN-14: combs given and taken, 0 for none. */
    val combChanges: CombChanges = CombChanges.NONE,
    val notes: String = "",
    /** WA-02: who inspected. */
    val personId: UUID? = null,
)

/** A saved photo of the inspection with the state of its file. */
data class PhotoItem(val attachment: Attachment, val file: AttachmentFileState)

/** PH-01, AT-03: why the last photo was not added. */
enum class PhotoMessage { LIMIT_REACHED, NOT_USABLE }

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
    /** PH-02: the photos of a saved inspection, in the order they were added. */
    val photos: List<PhotoItem> = emptyList(),
    /** PH-01: addresses of the photos of a new inspection, attached when it is saved. */
    val pending: List<String> = emptyList(),
    val photoMessage: PhotoMessage? = null,
    /** AT-07: say that the photos are lost with the phone without a sync folder. */
    val noSyncHint: Boolean = false,
    /** AT-08: the photo that waits for the confirmation of its removal. */
    val removingPhoto: UUID? = null,
    /** IN-14: the section of the combs given and taken is unfolded. */
    val combsOpen: Boolean = false,
) {
    /** PH-01: how many photos the inspection has now, saved or pending. */
    val photoCount: Int get() = photos.size + pending.size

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
    private val photoAdder: AttachmentAdder,
    attachments: AttachmentRepository,
    private val files: AttachmentFiles,
    sync: SyncService,
    private val captured: CapturedPhotos,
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
        // PH-01: photos taken with the camera in the app arrive while this form stays open behind the camera.
        captured.clear()
        viewModelScope.launch {
            captured.photos.collect { if (it.isNotEmpty()) addPhotos(captured.take()) }
        }
        if (id != null) {
            // PH-02, AT-05, AT-06: the photos with the state of their files, renewed when a sync ends.
            viewModelScope.launch {
                combine(attachments.observePhotos(id), sync.status) { list, _ -> list }.collect { list ->
                    val present = files.keys()
                    val damaged = files.damagedKeys()
                    val items = list.map { photo ->
                        PhotoItem(photo, if (photo.fileKey in present) AttachmentFileState.LOADED else if (photo.fileKey in damaged) AttachmentFileState.DAMAGED else AttachmentFileState.LOADING)
                    }
                    _state.update { it.copy(photos = items) }
                }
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
                        it.copy(loading = false, form = inspection.toForm(), combsOpen = !inspection.combChanges.isEmpty)
                    }
                }
            }
        }
    }

    /** IN-14: folds or unfolds the section of the combs given and taken. */
    fun toggleCombs() = _state.update { it.copy(combsOpen = !it.combsOpen) }

    fun update(form: InspectionForm) = _state.update { it.copy(form = form) }

    /** TP-12: sets the values of [template] in the fields that are still empty and leaves the others as entered. */
    fun fillFrom(template: Template) {
        val content = template.content as? TemplateContent.Inspection ?: return
        _state.update { it.copy(form = it.form.filledFrom(content), combsOpen = it.combsOpen || !content.combChanges.isEmpty) }
    }

    /** IN-03: picking the chosen value again sets it back to "not assessed". */
    fun pickStrength(value: Int) = _state.update { it.copy(form = it.form.copy(strength = value.unlessEqual(it.form.strength))) }

    fun pickFoodStores(value: Int) = _state.update { it.copy(form = it.form.copy(foodStores = value.unlessEqual(it.form.foodStores))) }

    /** PH-01, PH-04, PH-06: adds photos to a saved inspection, or keeps them until a new one is saved. */
    fun addPhotos(uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            if (id == null) {
                val room = (Attachment.MAX_PHOTOS_PER_INSPECTION - _state.value.photoCount).coerceAtLeast(0)
                _state.update {
                    it.copy(
                        pending = it.pending + uris.take(room),
                        photoMessage = if (uris.size > room) PhotoMessage.LIMIT_REACHED else it.photoMessage,
                    )
                }
            } else {
                uris.forEach { uri -> if (!attach(id, uri)) return@launch }
            }
        }
    }

    /** Adds one photo; false when the rest should not be tried (limit, inspection gone). */
    private suspend fun attach(inspectionId: UUID, uri: String): Boolean =
        when (val result = photoAdder.add(AttachmentKind.PHOTO, inspectionId, uri)) {
            is AddResult.Added -> {
                if (result.noSyncHint) _state.update { it.copy(noSyncHint = true) }
                true
            }
            is AddResult.NotImported -> {
                _state.update { it.copy(photoMessage = PhotoMessage.NOT_USABLE) }
                true
            }
            is AddResult.Rejected -> {
                _state.update { it.copy(photoMessage = PhotoMessage.LIMIT_REACHED) }
                false
            }
            AddResult.OwnerNotFound -> false
        }

    /** PH-02: the content of a saved photo's file, for its thumbnail and the full-screen view. */
    suspend fun photoBytes(fileKey: String): ByteArray? = files.read(fileKey)

    fun removePending(uri: String) = _state.update { it.copy(pending = it.pending - uri) }

    fun photoMessageShown() = _state.update { it.copy(photoMessage = null) }

    /** AT-07: the hint was read; an inspection saved with its first photos closes now. */
    fun dismissHint() = _state.update { it.copy(noSyncHint = false, closed = closeAfterHint || it.closed) }

    private var closeAfterHint = false

    /** AT-08, PH-03: asks before a photo is removed. */
    fun requestRemovePhoto(photoId: UUID) = _state.update { it.copy(removingPhoto = photoId) }

    fun dismissRemovePhoto() = _state.update { it.copy(removingPhoto = null) }

    fun confirmRemovePhoto() {
        val photoId = _state.value.removingPhoto ?: return
        viewModelScope.launch {
            photoAdder.remove(photoId)
            _state.update { it.copy(removingPhoto = null) }
        }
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
            combChanges = form.combChanges,
            notes = form.notes,
            personId = form.personId,
        )
        viewModelScope.launch {
            val result = if (id == null) inspections.create(input) else inspections.update(id, input)
            if (result is WriteResult.Saved && id == null) {
                // PH-01: the photos kept for a new inspection are attached now that it exists.
                val pending = _state.value.pending
                for (uri in pending) if (!attach(result.value.meta.id, uri)) break
                _state.update { it.copy(pending = emptyList()) }
            }
            // AT-07: with the hint to read, the form closes only after it.
            closeAfterHint = _state.value.noSyncHint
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
    combChanges = combChanges.filledFrom(content.combChanges),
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
    combChanges = combChanges,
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
