package de.oswaldpitscheider.hivedirector.feature.inspections.feeding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.PersonChoices
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.FeedingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.FeedingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseMilli
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

/** The form of a feeding as entered (FD-04, FD-06). */
data class FeedingForm(
    val date: LocalDate,
    val feed: FeedKind? = null,
    /** FD-02: only used for [FeedKind.OTHER]. */
    val unit: FeedUnit = FeedUnit.KILOGRAM,
    val product: String = "",
    /** FD-04: litres or kilograms with up to two decimals, comma or point. */
    val amount: String = "",
    val personId: UUID? = null,
    val notes: String = "",
    /** FD-06: create the task to feed again, in [remindDays] days. */
    val remind: Boolean = false,
    val remindDays: String = FeedingInput.DEFAULT_REMIND_DAYS.toString(),
)

/** Parts of the form that can show an error. */
enum class FeedingField { DATE, FEED, PRODUCT, AMOUNT, REMIND_DAYS }

data class FeedingEditState(
    val isNew: Boolean,
    val today: LocalDate,
    val form: FeedingForm,
    val loading: Boolean = false,
    /** LO-08: the display name; null without a name and a hive. */
    val colonyName: String? = null,
    val errors: Map<FeedingField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the feeding no longer exists. */
    val closed: Boolean = false,
    val people: List<Person> = emptyList(),
) {
    /** WA-02: "nobody" first, then the active people and the feeding's own person. */
    val persons: List<Pair<UUID?, String>> get() = PersonChoices.options(people, form.personId)

    /** FD-02: the unit of the amount; null until a feed is chosen. */
    val unit: FeedUnit? get() = form.feed?.unitOr(form.unit)

    /** FD-02: only "other" lets the beekeeper choose the unit. */
    val unitChoosable: Boolean get() = form.feed == FeedKind.OTHER

    /** FD-06: only a new feeding offers the task to feed again. */
    val offersReminder: Boolean get() = isNew
}

/** FD-03 to FD-07: records a feeding of [colonyId] when [id] is null, otherwise edits the feeding. */
@HiltViewModel(assistedFactory = FeedingEditViewModel.Factory::class)
class FeedingEditViewModel @AssistedInject constructor(
    @Assisted("colonyId") private val colonyId: UUID,
    @Assisted("id") private val id: UUID?,
    private val feedings: FeedingRepository,
    colonies: ColonyRepository,
    persons: PersonRepository,
    settings: SettingsRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("colonyId") colonyId: UUID, @Assisted("id") id: UUID?): FeedingEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(FeedingEditState(isNew = id == null, today = today, form = FeedingForm(date = today), loading = id != null))
    val state: StateFlow<FeedingEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            colonies.observeDisplayNames().first()[colonyId].let { name -> _state.update { it.copy(colonyName = name) } }
        }
        viewModelScope.launch {
            persons.observeAll().collect { people -> _state.update { it.copy(people = people) } }
        }
        if (id == null) {
            // WA-02: a new feeding gets the person using this device.
            viewModelScope.launch {
                val me = settings.myPerson.first()
                _state.update { it.copy(form = it.form.copy(personId = it.form.personId ?: me)) }
            }
        } else {
            viewModelScope.launch {
                val record = feedings.observe(id).first()
                _state.update { if (record == null) it.copy(loading = false, closed = true) else it.copy(loading = false, form = record.toForm()) }
            }
        }
    }

    fun update(form: FeedingForm) = _state.update { it.copy(form = form) }

    /** Saves the feeding; a new one with the reminder on (FD-06) gets the task [taskTitle]. */
    fun save(taskTitle: String) {
        val state = _state.value
        val form = state.form
        val days = form.remindDays.trim().toIntOrNull()
        val remind = state.offersReminder && form.remind
        if (remind && (days == null || days !in FeedingInput.REMIND_DAYS)) {
            _state.update { it.copy(errors = mapOf(FeedingField.REMIND_DAYS to ValidationError.REMINDER_DAYS_OUT_OF_RANGE)) }
            return
        }
        // FD-04: up to two decimals, comma or point; anything else is no amount.
        val amount = when (val parsed = parseMilli(form.amount, maxDecimals = 2)) {
            is Validated.Valid -> parsed.value
            is Validated.Invalid -> {
                _state.update { it.copy(errors = mapOf(FeedingField.AMOUNT to ValidationError.FEEDING_AMOUNT_INVALID)) }
                return
            }
        }
        val input = FeedingInput(colonyId, form.date, form.feed, form.unit, form.product, amount, form.personId, form.notes)
        val task = if (remind && days != null) TaskInput(colonyId = colonyId, dueDate = form.date.plusDays(days.toLong()), title = taskTitle) else null
        viewModelScope.launch {
            val result = if (id == null) feedings.create(input, task) else feedings.update(id, input)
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
            feedings.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun Feeding.toForm() = FeedingForm(
    date = date,
    feed = feed,
    unit = unit,
    product = product.orEmpty(),
    amount = FeedAmounts.edit(amountMilli, Locale.getDefault()),
    personId = personId,
    notes = notes.orEmpty(),
)

private fun Set<ValidationError>.toFieldErrors(): Map<FeedingField, ValidationError> = associateBy {
    when (it) {
        ValidationError.DATE_IN_FUTURE -> FeedingField.DATE
        ValidationError.FEEDING_PRODUCT_TOO_LONG -> FeedingField.PRODUCT
        ValidationError.FEEDING_AMOUNT_INVALID -> FeedingField.AMOUNT
        else -> FeedingField.FEED
    }
}
