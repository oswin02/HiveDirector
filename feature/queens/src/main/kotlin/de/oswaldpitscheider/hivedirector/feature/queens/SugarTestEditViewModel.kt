package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.calculation.VarroaTests
import de.oswaldpitscheider.hivedirector.core.model.repository.VarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.SugarTestInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.parseMilli
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** The form fields of a powdered sugar test as typed, weights in grams with one decimal (BT-10). */
data class SugarTestForm(val date: LocalDate? = null, val gross: String = "", val empty: String = "", val mites: String = "")

enum class SugarTestField { DATE, GROSS, EMPTY, MITES }

/** BT-10: what is calculated from the weights while they are valid. */
data class SugarTestResult(val beeWeightTenths: Int, val bees: Int, val infestation: Double?)

data class SugarTestState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: SugarTestForm = SugarTestForm(),
    val result: SugarTestResult? = null,
    val today: LocalDate,
    val errors: Map<SugarTestField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
)

/** BT-10: records a powdered sugar test of [colonyId], or changes or deletes the test [id]. */
@HiltViewModel(assistedFactory = SugarTestEditViewModel.Factory::class)
class SugarTestEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("colonyId") private val colonyId: UUID?,
    private val tests: VarroaTestRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("id") id: UUID?, @Assisted("colonyId") colonyId: UUID?): SugarTestEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(SugarTestState(isNew = id == null, loading = id != null, form = SugarTestForm(date = today), today = today))
    val state: StateFlow<SugarTestState> = _state.asStateFlow()

    init {
        if (id != null) {
            viewModelScope.launch {
                val test = tests.observeSugarTest(id).first()
                _state.update {
                    if (test == null) it.copy(loading = false, closed = true)
                    else {
                        val form = SugarTestForm(test.date, tenths(test.grossWeightTenths), tenths(test.emptyWeightTenths), test.mites.toString())
                        it.copy(loading = false, form = form, result = resultOf(form))
                    }
                }
            }
        }
    }

    fun update(form: SugarTestForm) = _state.update { it.copy(form = form, result = resultOf(form)) }

    fun save() {
        val form = _state.value.form
        val gross = parseMilli(form.gross, maxDecimals = 1)
        val empty = parseMilli(form.empty, maxDecimals = 1)
        val mites = parseWholeNumber(form.mites)
        val errors = buildMap {
            if (form.date == null) put(SugarTestField.DATE, ValidationError.DATE_IN_FUTURE)
            weightError(gross)?.let { put(SugarTestField.GROSS, it) }
            weightError(empty)?.let { put(SugarTestField.EMPTY, it) }
            if (mites !is Validated.Valid || mites.value == null) put(SugarTestField.MITES, ValidationError.NUMBER_INVALID_FORMAT)
        }
        if (errors.isNotEmpty()) return _state.update { it.copy(errors = errors) }
        val input = SugarTestInput(
            colonyId = colonyId ?: UUID(0, 0),
            date = checkNotNull(form.date),
            grossWeightTenths = (gross as Validated.Valid).value!! / MILLI_PER_TENTH,
            emptyWeightTenths = (empty as Validated.Valid).value!! / MILLI_PER_TENTH,
            mites = (mites as Validated.Valid).value!!,
        )
        viewModelScope.launch {
            val result = if (id != null) tests.update(id, input) else tests.create(input.copy(colonyId = checkNotNull(colonyId)))
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = id != null) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            tests.deleteSugarTest(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    /** BT-10: what the weights give while they are valid and the gross weight is not below the empty weight. */
    private fun resultOf(form: SugarTestForm): SugarTestResult? {
        val gross = ((parseMilli(form.gross, 1) as? Validated.Valid)?.value ?: return null) / MILLI_PER_TENTH
        val empty = ((parseMilli(form.empty, 1) as? Validated.Valid)?.value ?: return null) / MILLI_PER_TENTH
        if (gross <= 0 || gross < empty) return null
        val mites = mitesOf(form)
        val test = SugarTest(RecordMeta(UUID(0, 0), 1, Instant.EPOCH, UUID(0, 0), null), UUID(0, 0), LocalDate.ofEpochDay(0), gross, empty, mites ?: 0)
        return SugarTestResult(VarroaTests.beeWeightTenths(test), VarroaTests.bees(test), mites?.let { VarroaTests.infestationPercent(test) })
    }

    private fun mitesOf(form: SugarTestForm): Int? = (parseWholeNumber(form.mites) as? Validated.Valid)?.value

    /** A weight is needed; blank or more than one decimal is an error. */
    private fun weightError(parsed: Validated<Int?>): ValidationError? = when (parsed) {
        is Validated.Invalid -> parsed.errors.first()
        is Validated.Valid -> if (parsed.value == null) ValidationError.NUMBER_INVALID_FORMAT else null
    }
}

/** Thousandths of a gram to tenths: [parseMilli] with one decimal always ends in two zeros. */
private const val MILLI_PER_TENTH = 100

/** 1524 becomes "152.4". */
private fun tenths(value: Int): String = "${value / 10}.${value % 10}"

private fun Set<ValidationError>.toFieldErrors(): Map<SugarTestField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.SUGAR_WEIGHT_INVALID, ValidationError.SUGAR_GROSS_BELOW_EMPTY -> SugarTestField.GROSS to error
        ValidationError.SUGAR_MITES_INVALID -> SugarTestField.MITES to error
        ValidationError.DATE_IN_FUTURE, ValidationError.COLONY_NOT_FOUND -> SugarTestField.DATE to error
        else -> null
    }
}.toMap()
