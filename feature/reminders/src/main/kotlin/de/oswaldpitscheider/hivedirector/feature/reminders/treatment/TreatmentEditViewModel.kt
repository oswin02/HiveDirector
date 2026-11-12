package de.oswaldpitscheider.hivedirector.feature.reminders.treatment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.repository.MedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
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

/** The form fields as typed or picked. The withdrawal days start empty (RM-11). */
data class TreatmentForm(
    val date: LocalDate,
    val endDate: LocalDate? = null,
    val product: String = "",
    val dose: String = "",
    val withdrawalDays: String = "",
    val notes: String = "",
    /** WA-02: who treated. */
    val personId: UUID? = null,
    /** TR-03: the purchase of the medicine. */
    val purchaseId: UUID? = null,
)

/** Fields that can show an error message. */
enum class TreatmentField { DATE, END_DATE, PRODUCT, WITHDRAWAL_DAYS }

data class TreatmentEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: TreatmentForm,
    val loading: Boolean = false,
    /** LO-08: the display name; null without a name and a hive. */
    val colonyName: String? = null,
    val errors: Map<TreatmentField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the treatment no longer exists. */
    val closed: Boolean = false,
    /** Everyone, in natural order; [persons] are the ones offered. */
    val people: List<Person> = emptyList(),
    /** TR-03: the purchases to choose from, newest first. */
    val purchases: List<MedicinePurchase> = emptyList(),
) {
    /** WA-02: "nobody" first, then the active people and the treatment's own person. */
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, form.personId)
}

/** Records a new treatment of [colonyId] when [id] is null, otherwise edits it (RM-10–RM-15). */
@HiltViewModel(assistedFactory = TreatmentEditViewModel.Factory::class)
class TreatmentEditViewModel @AssistedInject constructor(
    @Assisted("colonyId") private val colonyId: UUID,
    @Assisted("id") private val id: UUID?,
    @Assisted("templateId") private val templateId: UUID?,
    private val treatments: TreatmentRepository,
    private val templates: TemplateRepository,
    colonies: ColonyRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    purchases: MedicinePurchaseRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("colonyId") colonyId: UUID,
            @Assisted("id") id: UUID?,
            @Assisted("templateId") templateId: UUID?,
        ): TreatmentEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(
        TreatmentEditState(isNew = id == null, today = today, form = TreatmentForm(date = today), loading = id != null),
    )
    val state: StateFlow<TreatmentEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            colonies.observeDisplayNames().first()[colonyId].let { name -> _state.update { it.copy(colonyName = name) } }
        }
        viewModelScope.launch {
            persons.observeAll().collect { people -> _state.update { it.copy(people = people) } }
        }
        viewModelScope.launch {
            purchases.observeAll().collect { all -> _state.update { it.copy(purchases = all) } }
        }
        if (id == null) {
            // TP-11: a form from a template starts with its values, the withdrawal days only if the template holds them.
            if (templateId != null) {
                viewModelScope.launch {
                    val content = templates.find(templateId)?.content as? TemplateContent.Treatment ?: return@launch
                    _state.update { it.copy(form = it.form.filledFrom(content, today)) }
                }
            }
            // WA-02: a new treatment gets the person using this device.
            viewModelScope.launch {
                val me = settings.myPerson.first()
                _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
            }
        }
        if (id != null) {
            viewModelScope.launch {
                val treatment = treatments.observe(id).first()
                _state.update {
                    if (treatment == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = treatment.toForm())
                }
            }
        }
    }

    fun update(form: TreatmentForm) = _state.update { it.copy(form = form) }

    /**
     * TR-03: names the purchase the medicine came from; an empty product takes the purchase's product. The dose and the
     * withdrawal period stay the beekeeper's entry, the app never suggests them (RM-11).
     */
    fun pickPurchase(purchaseId: UUID?) = _state.update {
        val purchase = purchaseId?.let { id -> it.purchases.find { p -> p.meta.id == id } }
        val product = if (it.form.product.isBlank() && purchase != null) purchase.product else it.form.product
        it.copy(form = it.form.copy(purchaseId = purchaseId, product = product))
    }

    fun save() {
        val form = _state.value.form
        val withdrawalDays = parseWholeNumber(form.withdrawalDays)
        if (withdrawalDays is Validated.Invalid) {
            _state.update { it.copy(errors = mapOf(TreatmentField.WITHDRAWAL_DAYS to ValidationError.NUMBER_INVALID_FORMAT)) }
            return
        }
        val input = TreatmentInput(
            colonyId = colonyId,
            date = form.date,
            endDate = form.endDate,
            product = form.product,
            dose = form.dose,
            withdrawalDays = (withdrawalDays as Validated.Valid).value,
            notes = form.notes,
            personId = form.personId,
            purchaseId = form.purchaseId,
        )
        viewModelScope.launch {
            val result = if (id == null) treatments.create(input) else treatments.update(id, input)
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
            treatments.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

/** TP-11, TP-05: the dates and values of a treatment made from [content] today. */
private fun TreatmentForm.filledFrom(content: TemplateContent.Treatment, today: LocalDate) = copy(
    date = today,
    endDate = content.lengthDays?.let { today.plusDays(it - 1L) },
    product = content.product,
    dose = content.dose.orEmpty(),
    withdrawalDays = content.withdrawalDays?.toString().orEmpty(),
    notes = content.notes.orEmpty(),
)

private fun Treatment.toForm() = TreatmentForm(
    date = date,
    endDate = endDate,
    product = product,
    dose = dose.orEmpty(),
    withdrawalDays = withdrawalDays.toString(),
    notes = notes.orEmpty(),
    personId = personId,
    purchaseId = purchaseId,
)

internal fun Set<ValidationError>.toFieldErrors(): Map<TreatmentField, ValidationError> =
    mapNotNull { error -> error.field()?.let { it to error } }.toMap()

private fun ValidationError.field(): TreatmentField? = when (this) {
    ValidationError.DATE_IN_FUTURE -> TreatmentField.DATE
    ValidationError.END_BEFORE_START -> TreatmentField.END_DATE
    ValidationError.PRODUCT_MISSING -> TreatmentField.PRODUCT
    ValidationError.WITHDRAWAL_DAYS_MISSING, ValidationError.WITHDRAWAL_DAYS_NEGATIVE -> TreatmentField.WITHDRAWAL_DAYS
    else -> null
}
