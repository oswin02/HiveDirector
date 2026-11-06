package de.oswaldpitscheider.hivedirector.feature.hives.hive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypes
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The form fields as typed or picked. */
data class HiveForm(
    val number: String = "",
    val name: String = "",
    val apiaryId: UUID? = null,
    val status: HiveStatus = HiveStatus.ACTIVE,
    val notes: String = "",
    /** HT-03: the picked type. */
    val type: HiveTypeChoice = HiveTypeChoice.None,
    /** HT-06: the hive has an own type deleted on another device, kept until another type is picked. */
    val deletedType: Boolean = false,
)

/** Fields that can show an error message. */
enum class HiveField { NUMBER, STATUS }

data class ApiaryOption(val id: UUID, val name: String)

data class HiveEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: HiveForm = HiveForm(),
    /** Apiaries to pick from, by name. */
    val apiaries: List<ApiaryOption> = emptyList(),
    /** HT-03: the types to pick from, "No type" last. */
    val typeChoices: List<HiveTypeChoice> = emptyList(),
    val errors: Map<HiveField, ValidationError> = emptyMap(),
    /** Set when a new hive was saved, so its detail with the QR code can open (HM-14). */
    val createdId: UUID? = null,
    /** The screen should close: saved, or the hive no longer exists. */
    val closed: Boolean = false,
    /** LF-13: the deletion waits for the confirmation. */
    val confirmingDelete: Boolean = false,
    /** HM-16: the hive is occupied, so the app explains why it cannot be deleted. */
    val deleteBlocked: Boolean = false,
)

/** Creates a hive when [id] is null, otherwise edits it (HM-10–12, HM-16, HM-17). */
@HiltViewModel(assistedFactory = HiveEditViewModel.Factory::class)
class HiveEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val hives: HiveRepository,
    apiaries: ApiaryRepository,
    types: OwnHiveTypeRepository,
    typeSettings: HiveTypeSettingRepository,
    private val colonies: ColonyRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): HiveEditViewModel
    }

    private val _state = MutableStateFlow(HiveEditState(isNew = id == null, loading = id != null))
    val state: StateFlow<HiveEditState> = _state.asStateFlow()

    /** HT-06: the own type deleted elsewhere that the hive keeps until another type is picked. */
    private var deletedOwnTypeId: UUID? = null

    init {
        viewModelScope.launch {
            apiaries.observeAll().collect { list ->
                _state.update { state -> state.copy(apiaries = list.map { ApiaryOption(it.meta.id, it.name) }) }
            }
        }
        viewModelScope.launch {
            combine(types.observeAll(), typeSettings.observeAll(), ::Pair).collect { (list, changed) ->
                _state.update { it.copy(typeChoices = HiveTypes.choices(list, changed)) }
            }
        }
        if (id != null) {
            viewModelScope.launch {
                val hive = hives.observe(id).first()
                val choices = HiveTypes.choices(types.observeAll().first(), typeSettings.observeAll().first())
                if (hive != null && hive.type == null && HiveTypes.choiceOf(hive, choices) == null) deletedOwnTypeId = hive.ownTypeId
                _state.update {
                    if (hive == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = hive.toForm(choices))
                }
            }
        }
    }

    fun update(form: HiveForm) = _state.update { it.copy(form = form) }

    /** HM-16: an occupied hive is not deleted, the app explains why instead of asking. */
    fun requestDelete() {
        val hiveId = id ?: return
        viewModelScope.launch {
            val occupied = colonies.observeOpenPlacements().first().any { it.hiveId == hiveId }
            _state.update { if (occupied) it.copy(deleteBlocked = true) else it.copy(confirmingDelete = true) }
        }
    }

    fun confirmDelete() {
        val hiveId = id ?: return
        viewModelScope.launch {
            val result = hives.delete(hiveId)
            // A rejection means the hive became occupied meanwhile.
            _state.update {
                if (result is WriteResult.Rejected) it.copy(confirmingDelete = false, deleteBlocked = true) else it.copy(confirmingDelete = false, closed = true)
            }
        }
    }

    fun dismissDialog() = _state.update { it.copy(confirmingDelete = false, deleteBlocked = false) }

    fun save() {
        val form = _state.value.form
        val input = HiveInput(
            number = form.number,
            name = form.name,
            apiaryId = form.apiaryId,
            status = form.status,
            notes = form.notes,
            type = (form.type as? HiveTypeChoice.Predefined)?.type,
            ownTypeId = if (form.deletedType) deletedOwnTypeId else (form.type as? HiveTypeChoice.Own)?.id,
        )
        viewModelScope.launch {
            val result = if (id == null) hives.create(input) else hives.update(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved -> it.copy(
                        errors = emptyMap(),
                        createdId = if (id == null) result.value.meta.id else null,
                        closed = true,
                    )
                    WriteResult.NotFound -> it.copy(closed = true)
                }
            }
        }
    }
}

private fun Hive.toForm(choices: List<HiveTypeChoice>): HiveForm {
    val type = HiveTypes.choiceOf(this, choices)
    return HiveForm(
        number = number.value,
        name = name.orEmpty(),
        apiaryId = apiaryId,
        status = status,
        notes = notes.orEmpty(),
        type = type ?: HiveTypeChoice.None,
        deletedType = type == null,
    )
}

private fun Set<ValidationError>.toFieldErrors(): Map<HiveField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): HiveField? = when (this) {
    ValidationError.HIVE_NUMBER_MISSING,
    ValidationError.HIVE_NUMBER_TOO_LONG,
    ValidationError.HIVE_NUMBER_CONTAINS_PIPE,
    ValidationError.HIVE_NUMBER_TAKEN,
    -> HiveField.NUMBER
    ValidationError.HIVE_OCCUPIED -> HiveField.STATUS
    else -> null
}
