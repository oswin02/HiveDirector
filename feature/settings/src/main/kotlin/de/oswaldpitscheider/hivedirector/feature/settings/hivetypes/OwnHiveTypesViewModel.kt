package de.oswaldpitscheider.hivedirector.feature.settings.hivetypes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypes
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveTypeSettingInput
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelColours
import kotlinx.coroutines.flow.first
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.OwnHiveTypeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class OwnTypeRow(val id: UUID, val name: String, val hives: Int, val colour: LabelColour = LabelColour.TEAL)

/** HT-11: a predefined type as it is now; [name] is null while it shows the name in the app's language (HT-12). */
data class PredefinedTypeRow(
    val type: HiveType,
    val name: String?,
    val colour: LabelColour,
    val removalAllowed: Boolean,
    val combWeight: Grams?,
)

/** The dialog for adding ([id] null) or editing an own type, or for editing the predefined [type]. */
data class OwnTypeForm(
    val id: UUID? = null,
    val type: HiveType? = null,
    val name: String = "",
    /** HT-10: the label colour. */
    val colour: LabelColour = LabelColour.TEAL,
    val error: ValidationError? = null,
    /** HT-12: honey can be removed from hives of this type. */
    val removalAllowed: Boolean = true,
    /** HV-20: the weight of a full honey comb in kg, as typed; empty for none. */
    val combWeight: String = "",
    val weightError: ValidationError? = null,
    /** HT-06: deleting was refused because this many hives have the type. */
    val inUseBy: Int? = null,
    /** LF-13: the deletion waits for the confirmation. */
    val confirmingDelete: Boolean = false,
)

data class OwnHiveTypesState(
    val loading: Boolean = true,
    val types: List<OwnTypeRow> = emptyList(),
    val predefined: List<PredefinedTypeRow> = emptyList(),
    val form: OwnTypeForm? = null,
)

/** The own hive types of the operation (HT-04 to HT-06). */
@HiltViewModel
class OwnHiveTypesViewModel @Inject constructor(
    private val types: OwnHiveTypeRepository,
    private val settings: HiveTypeSettingRepository,
) : ViewModel() {

    private val form = MutableStateFlow<OwnTypeForm?>(null)

    val state: StateFlow<OwnHiveTypesState> = combine(types.observeAll(), types.observeUsage(), settings.observeAll(), form) { list, usage, changed, form ->
        OwnHiveTypesState(
            loading = false,
            types = list.map { OwnTypeRow(it.meta.id, it.name, usage[it.meta.id] ?: 0, it.colour) },
            predefined = HiveType.entries.map { type -> predefinedRow(type, changed.firstOrNull { it.code == type }) },
            form = form,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, OwnHiveTypesState())

    /** HT-10: a new type is offered the first free colour. */
    fun startAdd() {
        viewModelScope.launch { form.value = OwnTypeForm(colour = LabelColours.suggest(types.observeAll().first())) }
    }

    fun startEdit(id: UUID) {
        viewModelScope.launch {
            val type = types.observeAll().first().find { it.meta.id == id } ?: return@launch
            form.value = OwnTypeForm(
                id = type.meta.id, name = type.name, colour = type.colour,
                removalAllowed = type.removalAllowed, combWeight = type.combWeight?.toInput().orEmpty(),
            )
        }
    }

    /** HT-11: opens a predefined type with the values it has now. */
    fun startEditPredefined(type: HiveType) {
        val row = state.value.predefined.first { it.type == type }
        form.value = OwnTypeForm(
            type = type, name = row.name.orEmpty(), colour = row.colour,
            removalAllowed = row.removalAllowed, combWeight = row.combWeight?.toInput().orEmpty(),
        )
    }

    fun edit(name: String) = form.update { it?.copy(name = name, error = null, inUseBy = null) }

    fun setRemovalAllowed(allowed: Boolean) = form.update { it?.copy(removalAllowed = allowed) }

    fun editWeight(weight: String) = form.update { it?.copy(combWeight = weight, weightError = null) }

    fun pickColour(colour: LabelColour) = form.update { it?.copy(colour = colour) }

    fun cancel() {
        form.value = null
    }

    fun save() {
        val current = form.value ?: return
        current.type?.let { return savePredefined(current, it) }
        val input = OwnHiveTypeInput(current.name, current.colour, current.removalAllowed, current.combWeight)
        viewModelScope.launch {
            val result = if (current.id == null) types.create(input) else types.update(current.id, input)
            when (result) {
                is WriteResult.Saved -> form.value = null
                is WriteResult.Rejected -> form.update { it?.withErrors(result.errors) }
                WriteResult.NotFound -> form.value = null
            }
        }
    }

    /** HT-11: only what differs from the defaults of the type is kept. */
    private fun savePredefined(current: OwnTypeForm, type: HiveType) {
        val input = HiveTypeSettingInput(
            code = type,
            name = current.name,
            colour = current.colour.takeIf { it != defaultColour(type) },
            removalAllowed = current.removalAllowed.takeIf { it != HiveTypes.removalAllowed(type, null) },
            combWeightKg = current.combWeight,
        )
        viewModelScope.launch {
            when (val result = settings.save(input)) {
                is WriteResult.Saved, WriteResult.NotFound -> form.value = null
                is WriteResult.Rejected -> form.update { it?.withErrors(result.errors) }
            }
        }
    }

    /** HT-11: returns the predefined type of the open dialog to its defaults. */
    fun reset() {
        val type = form.value?.type ?: return
        viewModelScope.launch {
            settings.reset(type)
            form.value = null
        }
    }

    /** LF-13: asks first; HT-06: a type that hives have is not asked about, the app says how many hives have it. */
    fun requestDelete() {
        val id = form.value?.id ?: return // a predefined type has no id and cannot be deleted (HT-11)
        val hives = state.value.types.find { it.id == id }?.hives ?: 0
        form.update { it?.copy(inUseBy = hives.takeIf { count -> count > 0 }, confirmingDelete = hives == 0) }
    }

    fun dismissDelete() = form.update { it?.copy(confirmingDelete = false) }

    /** HT-06: deletes the type of the open dialog, or says how many hives have it. */
    fun delete() {
        val id = form.value?.id ?: return
        viewModelScope.launch {
            when (types.delete(id)) {
                is WriteResult.Rejected -> form.update { it?.copy(inUseBy = state.value.types.find { row -> row.id == id }?.hives) }
                is WriteResult.Saved, WriteResult.NotFound -> form.value = null
            }
        }
    }
}

private fun defaultColour(type: HiveType): LabelColour = LabelColour.entries.first { it.rgb == LabelColours.of(type) }

private fun predefinedRow(type: HiveType, setting: HiveTypeSetting?) = PredefinedTypeRow(
    type = type,
    name = HiveTypes.name(type, setting),
    colour = setting?.colour ?: defaultColour(type),
    removalAllowed = HiveTypes.removalAllowed(type, setting),
    combWeight = HiveTypes.combWeight(type, setting),
)

/** A weight as it is typed again: kg with a point, up to two decimals, no trailing zeros. */
private fun Grams.toInput(): String = java.math.BigDecimal(value).movePointLeft(3).stripTrailingZeros().toPlainString()

/** The weight errors belong to the weight field, every other one to the name. */
private fun OwnTypeForm.withErrors(errors: Set<ValidationError>): OwnTypeForm {
    val weight = errors.firstOrNull { it in WEIGHT_ERRORS }
    return copy(error = errors.firstOrNull { it !in WEIGHT_ERRORS }, weightError = weight)
}

private val WEIGHT_ERRORS = setOf(
    ValidationError.WEIGHT_TOO_MANY_DECIMALS, ValidationError.AMOUNT_INVALID_FORMAT, ValidationError.AMOUNT_TOO_MANY_DECIMALS,
    ValidationError.AMOUNT_NOT_POSITIVE, ValidationError.AMOUNT_TOO_LARGE,
)
