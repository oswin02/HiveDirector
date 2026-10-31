package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The form fields as typed. */
data class ApiaryForm(
    val name: String = "",
    val locationText: String = "",
    val latitude: String = "",
    val longitude: String = "",
    val notes: String = "",
)

/** Fields that can show an error message. */
enum class ApiaryField { NAME, LATITUDE, LONGITUDE }

data class ApiaryEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: ApiaryForm = ApiaryForm(),
    val errors: Map<ApiaryField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the apiary no longer exists. */
    val closed: Boolean = false,
)

/** Creates an apiary when [id] is null, otherwise edits or deletes it (HM-01–04). */
@HiltViewModel(assistedFactory = ApiaryEditViewModel.Factory::class)
class ApiaryEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val repository: ApiaryRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): ApiaryEditViewModel
    }

    private val _state = MutableStateFlow(ApiaryEditState(isNew = id == null, loading = id != null))
    val state: StateFlow<ApiaryEditState> = _state.asStateFlow()

    init {
        if (id != null) {
            viewModelScope.launch {
                val apiary = repository.observe(id).first()
                _state.update {
                    if (apiary == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = apiary.toForm())
                }
            }
        }
    }

    fun update(form: ApiaryForm) = _state.update { it.copy(form = form) }

    fun save() {
        val form = _state.value.form
        val latitude = parseDecimal(form.latitude)
        val longitude = parseDecimal(form.longitude)
        val formatErrors = buildMap {
            if (latitude is Validated.Invalid) put(ApiaryField.LATITUDE, ValidationError.NUMBER_INVALID_FORMAT)
            if (longitude is Validated.Invalid) put(ApiaryField.LONGITUDE, ValidationError.NUMBER_INVALID_FORMAT)
        }
        if (formatErrors.isNotEmpty()) {
            _state.update { it.copy(errors = formatErrors) }
            return
        }
        val input = ApiaryInput(
            name = form.name,
            locationText = form.locationText,
            latitude = (latitude as Validated.Valid).value,
            longitude = (longitude as Validated.Valid).value,
            notes = form.notes,
        )
        viewModelScope.launch {
            val result = if (id == null) repository.create(input) else repository.update(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors(form))
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            repository.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun Apiary.toForm() = ApiaryForm(
    name = name,
    locationText = locationText.orEmpty(),
    latitude = latitude?.toString().orEmpty(),
    longitude = longitude?.toString().orEmpty(),
    notes = notes.orEmpty(),
)

/** HM-02: an incomplete pair is shown at the empty field. Errors that belong to no field are not apiary errors. */
private fun Set<ValidationError>.toFieldErrors(form: ApiaryForm): Map<ApiaryField, ValidationError> =
    mapNotNull { error -> error.field(form)?.let { it to error } }.toMap()

private fun ValidationError.field(form: ApiaryForm): ApiaryField? = when (this) {
    ValidationError.NAME_MISSING -> ApiaryField.NAME
    ValidationError.LATITUDE_OUT_OF_RANGE -> ApiaryField.LATITUDE
    ValidationError.LONGITUDE_OUT_OF_RANGE -> ApiaryField.LONGITUDE
    ValidationError.COORDINATES_INCOMPLETE -> if (form.latitude.isBlank()) ApiaryField.LATITUDE else ApiaryField.LONGITUDE
    else -> null
}
