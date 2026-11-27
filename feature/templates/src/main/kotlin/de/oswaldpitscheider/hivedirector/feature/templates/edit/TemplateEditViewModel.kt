package de.oswaldpitscheider.hivedirector.feature.templates.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.FeedingTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentTemplateInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseMilli
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

/** The form of a template: the fields of every kind, numbers as typed; only the fields of [kind] are saved. */
data class TemplateForm(
    val kind: TemplateKind = TemplateKind.TREATMENT,
    val name: String = "",
    val quickAction: Boolean = false,
    val product: String = "",
    val dose: String = "",
    val lengthDays: String = "",
    /** RM-11, ADR 0043: starts empty and is filled only by the beekeeper. */
    val withdrawalDays: String = "",
    val title: String = "",
    val dueInDays: String = "0",
    val personId: UUID? = null,
    val inspection: InspectionTemplateInput = InspectionTemplateInput(),
    val notes: String = "",
    /** FD-12: the feed, for [FeedKind.OTHER] its unit, and the amount as typed (`product` is shared with the treatment). */
    val feed: FeedKind? = null,
    val feedUnit: FeedUnit = FeedUnit.KILOGRAM,
    val amount: String = "",
)

/** Fields that can show an error message. */
enum class TemplateField { NAME, PRODUCT, LENGTH_DAYS, WITHDRAWAL_DAYS, TITLE, DUE_IN_DAYS, INSPECTION, FEED, AMOUNT }

data class TemplateEditState(
    val isNew: Boolean,
    val form: TemplateForm = TemplateForm(),
    val loading: Boolean = false,
    val people: List<Person> = emptyList(),
    val errors: Map<TemplateField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the template no longer exists. */
    val closed: Boolean = false,
) {
    /** TP-01: the kind is chosen for a new template only. */
    val canChangeKind: Boolean get() = isNew

    /** FD-02: only "other" lets the beekeeper choose the unit. */
    val unitChoosable: Boolean get() = form.kind == TemplateKind.FEEDING && form.feed == FeedKind.OTHER

    /** FD-02: the unit of the amount; null until a feed is chosen. */
    val unit: FeedUnit? get() = form.feed?.unitOr(form.feedUnit)

    /** "Anyone" first, then the active people and the template's own person. */
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, form.personId)
}

/** Creates a template when [id] is null, otherwise edits it (TP-01 to TP-04). */
@HiltViewModel(assistedFactory = TemplateEditViewModel.Factory::class)
class TemplateEditViewModel @AssistedInject constructor(
    @Assisted private val id: UUID?,
    private val templates: TemplateRepository,
    persons: PersonRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID?): TemplateEditViewModel
    }

    private val _state = MutableStateFlow(TemplateEditState(isNew = id == null, loading = id != null))
    val state: StateFlow<TemplateEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            persons.observeAll().collect { people -> _state.update { it.copy(people = people) } }
        }
        if (id != null) {
            viewModelScope.launch {
                val template = templates.find(id)
                _state.update {
                    if (template == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = template.toForm())
                }
            }
        }
    }

    /** The kind of an existing template stays as it is (TP-01). */
    fun update(form: TemplateForm) = _state.update {
        it.copy(form = if (it.canChangeKind) form else form.copy(kind = it.form.kind))
    }

    fun save() {
        val form = _state.value.form
        val numbers = listOf(
            TemplateField.LENGTH_DAYS to form.lengthDays,
            TemplateField.WITHDRAWAL_DAYS to form.withdrawalDays,
            TemplateField.DUE_IN_DAYS to form.dueInDays,
        ).associate { (field, text) -> field to parseWholeNumber(text) }
        val badNumbers = numbers.filterValues { it is Validated.Invalid }.mapValues { ValidationError.NUMBER_INVALID_FORMAT }
            .filterKeys { it in form.kind.numberFields }
        if (badNumbers.isNotEmpty()) {
            _state.update { it.copy(errors = badNumbers) }
            return
        }
        fun number(field: TemplateField) = (numbers.getValue(field) as Validated.Valid).value
        val content = when (form.kind) {
            TemplateKind.TREATMENT -> TreatmentTemplateInput(
                form.product, form.dose, number(TemplateField.LENGTH_DAYS), number(TemplateField.WITHDRAWAL_DAYS), form.notes,
            )
            TemplateKind.TASK -> TaskTemplateInput(form.title, number(TemplateField.DUE_IN_DAYS), form.personId, form.notes)
            TemplateKind.INSPECTION -> form.inspection.copy(notes = form.notes)
            TemplateKind.FEEDING -> {
                // FD-04: up to two decimals, comma or point; anything else is no amount.
                val amount = (parseMilli(form.amount, maxDecimals = 2) as? Validated.Valid)?.value
                if (form.amount.isNotBlank() && amount == null) {
                    _state.update { it.copy(errors = mapOf(TemplateField.AMOUNT to ValidationError.FEEDING_AMOUNT_INVALID)) }
                    return
                }
                FeedingTemplateInput(form.feed, form.feedUnit, form.product, amount, form.notes)
            }
        }
        val input = TemplateInput(form.name, form.quickAction, content)
        viewModelScope.launch {
            val result = if (id == null) templates.create(input) else templates.update(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved -> it.copy(errors = emptyMap(), closed = true)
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
            templates.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

/** The number fields of a kind, which are checked before saving. */
private val TemplateKind.numberFields: Set<TemplateField>
    get() = when (this) {
        TemplateKind.TREATMENT -> setOf(TemplateField.LENGTH_DAYS, TemplateField.WITHDRAWAL_DAYS)
        TemplateKind.TASK -> setOf(TemplateField.DUE_IN_DAYS)
        TemplateKind.INSPECTION, TemplateKind.FEEDING -> emptySet()
    }

private fun Template.toForm(): TemplateForm {
    val base = TemplateForm(kind = kind, name = name, quickAction = quickAction, notes = content.notes.orEmpty())
    return when (val c = content) {
        is TemplateContent.Treatment -> base.copy(
            product = c.product, dose = c.dose.orEmpty(), lengthDays = c.lengthDays?.toString().orEmpty(),
            withdrawalDays = c.withdrawalDays?.toString().orEmpty(),
        )
        is TemplateContent.Task -> base.copy(title = c.title, dueInDays = c.dueInDays.toString(), personId = c.personId)
        is TemplateContent.Inspection -> base.copy(
            inspection = (TemplateInput.of(this).content as InspectionTemplateInput).copy(notes = null),
        )
        is TemplateContent.Feeding -> base.copy(
            feed = c.feed, feedUnit = c.unit ?: FeedUnit.KILOGRAM, product = c.product.orEmpty(),
            amount = c.amountMilli?.let { NumberFormat.getNumberInstance(Locale.getDefault()).apply { minimumFractionDigits = 0; maximumFractionDigits = 2; isGroupingUsed = false }.format(it / 1000.0) }.orEmpty(),
        )
    }
}

private fun Set<ValidationError>.toFieldErrors(): Map<TemplateField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): TemplateField? = when (this) {
    ValidationError.NAME_MISSING, ValidationError.NAME_TOO_LONG, ValidationError.TEMPLATE_NAME_TAKEN -> TemplateField.NAME
    ValidationError.PRODUCT_MISSING, ValidationError.FEEDING_PRODUCT_TOO_LONG -> TemplateField.PRODUCT
    ValidationError.FEED_MISSING -> TemplateField.FEED
    ValidationError.FEEDING_AMOUNT_INVALID -> TemplateField.AMOUNT
    ValidationError.LENGTH_DAYS_OUT_OF_RANGE -> TemplateField.LENGTH_DAYS
    ValidationError.WITHDRAWAL_DAYS_NEGATIVE -> TemplateField.WITHDRAWAL_DAYS
    ValidationError.TITLE_MISSING -> TemplateField.TITLE
    ValidationError.DUE_IN_DAYS_OUT_OF_RANGE -> TemplateField.DUE_IN_DAYS
    ValidationError.INSPECTION_TEMPLATE_EMPTY, ValidationError.STRENGTH_OUT_OF_RANGE, ValidationError.FOOD_STORES_OUT_OF_RANGE,
    ValidationError.BROOD_FRAMES_OUT_OF_RANGE -> TemplateField.INSPECTION
    else -> null
}
