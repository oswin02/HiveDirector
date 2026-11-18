package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.VarroaTests
import de.oswaldpitscheider.hivedirector.core.model.repository.VarroaTestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.NeedleTestInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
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

/** The form fields of a needle test as typed (BT-09). */
data class NeedleTestForm(val date: LocalDate? = null, val tested: String = "100", val cleared: String = "")

enum class NeedleTestField { DATE, TESTED, CLEARED }

data class NeedleTestState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: NeedleTestForm = NeedleTestForm(),
    /** BT-09: the percentage cleared while the numbers are valid, else null. */
    val percent: Double? = null,
    val today: LocalDate,
    val errors: Map<NeedleTestField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
)

/** BT-09: records a needle test of [colonyId], or changes or deletes the test [id]. */
@HiltViewModel(assistedFactory = NeedleTestEditViewModel.Factory::class)
class NeedleTestEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("colonyId") private val colonyId: UUID?,
    private val tests: VarroaTestRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("id") id: UUID?, @Assisted("colonyId") colonyId: UUID?): NeedleTestEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(NeedleTestState(isNew = id == null, loading = id != null, form = NeedleTestForm(date = today), today = today))
    val state: StateFlow<NeedleTestState> = _state.asStateFlow()

    init {
        if (id != null) {
            viewModelScope.launch {
                val test = tests.observeNeedleTest(id).first()
                _state.update {
                    if (test == null) it.copy(loading = false, closed = true)
                    else {
                        val form = NeedleTestForm(test.date, test.cellsTested.toString(), test.cellsCleared.toString())
                        it.copy(loading = false, form = form, percent = percentOf(form))
                    }
                }
            }
        }
    }

    fun update(form: NeedleTestForm) = _state.update { it.copy(form = form, percent = percentOf(form)) }

    fun save() {
        val form = _state.value.form
        val tested = parseWholeNumber(form.tested)
        val cleared = parseWholeNumber(form.cleared)
        val errors = buildMap {
            if (form.date == null) put(NeedleTestField.DATE, ValidationError.DATE_IN_FUTURE)
            // A blank number is no number: the input needs both.
            if (tested !is Validated.Valid || tested.value == null) put(NeedleTestField.TESTED, ValidationError.NUMBER_INVALID_FORMAT)
            if (cleared !is Validated.Valid || cleared.value == null) put(NeedleTestField.CLEARED, ValidationError.NUMBER_INVALID_FORMAT)
        }
        if (errors.isNotEmpty()) return _state.update { it.copy(errors = errors) }
        val date = checkNotNull(form.date)
        viewModelScope.launch {
            val tests = tests
            val cellsTested = (tested as Validated.Valid).value!!
            val cellsCleared = (cleared as Validated.Valid).value!!
            val result = if (id != null) tests.update(id, NeedleTestInput(colonyId ?: UUID(0, 0), date, cellsTested, cellsCleared))
            else tests.create(NeedleTestInput(checkNotNull(colonyId), date, cellsTested, cellsCleared))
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
            tests.deleteNeedleTest(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    /** BT-09: the percentage while both numbers are valid. */
    private fun percentOf(form: NeedleTestForm): Double? {
        val tested = (parseWholeNumber(form.tested) as? Validated.Valid)?.value ?: return null
        val cleared = (parseWholeNumber(form.cleared) as? Validated.Valid)?.value ?: return null
        if (tested < 1 || cleared > tested) return null
        return VarroaTests.clearedPercent(NeedleTest(RecordMeta(UUID(0, 0), 1, Instant.EPOCH, UUID(0, 0), null), UUID(0, 0), LocalDate.ofEpochDay(0), tested, cleared))
    }
}

private fun Set<ValidationError>.toFieldErrors(): Map<NeedleTestField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.NEEDLE_CELLS_TESTED_INVALID -> NeedleTestField.TESTED to error
        ValidationError.NEEDLE_CELLS_CLEARED_OUT_OF_RANGE -> NeedleTestField.CLEARED to error
        ValidationError.DATE_IN_FUTURE, ValidationError.COLONY_NOT_FOUND -> NeedleTestField.DATE to error
        else -> null
    }
}.toMap()
