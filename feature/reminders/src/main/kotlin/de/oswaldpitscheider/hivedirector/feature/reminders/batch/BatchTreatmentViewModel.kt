package de.oswaldpitscheider.hivedirector.feature.reminders.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.repository.MedicinePurchaseRepository
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TreatmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import de.oswaldpitscheider.hivedirector.feature.reminders.treatment.TreatmentField
import de.oswaldpitscheider.hivedirector.feature.reminders.treatment.TreatmentForm
import de.oswaldpitscheider.hivedirector.feature.reminders.treatment.toFieldErrors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

data class BatchTreatmentState(
    val today: LocalDate,
    /** The withdrawal days start empty and are entered once for all colonies (RM-11). */
    val form: TreatmentForm,
    val count: Int,
    val errors: Map<TreatmentField, ValidationError> = emptyMap(),
    val people: List<Person> = emptyList(),
    /** TR-09: the purchases to choose from, newest first; the choice is offered only when there are some. */
    val purchases: List<MedicinePurchase> = emptyList(),
    /** How many treatments were saved; null until saved (WA-09). */
    val saved: Int? = null,
) {
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, form.personId)
}

/** WA-09: one form, one treatment per colony in [colonyIds] with the same values. */
@HiltViewModel(assistedFactory = BatchTreatmentViewModel.Factory::class)
class BatchTreatmentViewModel @AssistedInject constructor(
    @Assisted private val colonyIds: List<UUID>,
    private val treatments: TreatmentRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    purchases: MedicinePurchaseRepository,
    private val selection: ColonySelection,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyIds: List<UUID>): BatchTreatmentViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(BatchTreatmentState(today, TreatmentForm(date = today), colonyIds.size))
    val state: StateFlow<BatchTreatmentState> = _state.asStateFlow()

    init {
        viewModelScope.launch { persons.observeAll().collect { people -> _state.update { it.copy(people = people) } } }
        viewModelScope.launch { purchases.observeAll().collect { all -> _state.update { it.copy(purchases = all) } } }
        // WA-02: the treatments get the person using this device.
        viewModelScope.launch {
            val me = settings.myPerson.first()
            _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
        }
    }

    fun update(form: TreatmentForm) = _state.update { it.copy(form = form) }

    /**
     * TR-09: names the purchase of the medicine once for all colonies; an empty product takes the purchase's product. Dose and
     * withdrawal period stay the beekeeper's entry (RM-11).
     */
    fun pickPurchase(purchaseId: UUID?) = _state.update {
        val purchase = purchaseId?.let { id -> it.purchases.find { p -> p.meta.id == id } }
        val product = if (it.form.product.isBlank() && purchase != null) purchase.product else it.form.product
        it.copy(form = it.form.copy(purchaseId = purchaseId, product = product))
    }

    /** The first colony checks the values; only then are the others saved, so either all get a treatment or none. */
    fun save() {
        val form = _state.value.form
        val days = parseWholeNumber(form.withdrawalDays)
        if (days is Validated.Invalid) {
            _state.update { it.copy(errors = mapOf(TreatmentField.WITHDRAWAL_DAYS to ValidationError.NUMBER_INVALID_FORMAT)) }
            return
        }
        fun input(colonyId: UUID) = TreatmentInput(
            colonyId = colonyId,
            date = form.date,
            endDate = form.endDate,
            product = form.product,
            dose = form.dose,
            withdrawalDays = (days as Validated.Valid).value,
            notes = form.notes,
            personId = form.personId,
            purchaseId = form.purchaseId,
        )
        viewModelScope.launch {
            var saved = 0
            for (colonyId in colonyIds) {
                when (val result = treatments.create(input(colonyId))) {
                    is WriteResult.Rejected -> {
                        _state.update { it.copy(errors = result.errors.toFieldErrors()) }
                        return@launch
                    }
                    is WriteResult.Saved -> saved++
                    // A colony deleted meanwhile, e.g. by sync, is left out.
                    WriteResult.NotFound -> Unit
                }
            }
            selection.clear()
            _state.update { it.copy(errors = emptyMap(), saved = saved) }
        }
    }
}
