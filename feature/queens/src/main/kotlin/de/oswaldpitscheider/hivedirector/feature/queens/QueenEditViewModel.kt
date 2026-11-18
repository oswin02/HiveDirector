package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** The form fields as typed or picked (QN-01, QN-03, QN-05 to QN-07). */
data class QueenForm(
    val year: Int? = null,
    val number: String = "",
    val marked: Boolean = false,
    val clipped: Boolean = false,
    val breed: QueenBreed? = null,
    val line: String = "",
    val origin: QueenOrigin? = null,
    val status: QueenStatus = QueenStatus.ACTIVE,
    val statusDate: LocalDate? = null,
    val motherId: UUID? = null,
    val motherText: String = "",
    val father: QueenFather? = null,
    val fatherQueenId: UUID? = null,
    val fatherText: String = "",
    val mating: QueenMating? = null,
    val matingPlace: String = "",
    val matingDate: LocalDate? = null,
    val notes: String = "",
    /** QN-10: for a new queen from a colony, the day she heads it. */
    val from: LocalDate? = null,
)

enum class QueenField { YEAR, NUMBER, TEXT, STATUS_DATE, MOTHER, FATHER, MATING_DATE, FROM }

data class QueenEditState(
    val isNew: Boolean,
    val loading: Boolean = false,
    val form: QueenForm = QueenForm(),
    /** HM-26: the years to pick from, newest first. */
    val years: List<QueenYearOption> = emptyList(),
    /** QN-05: the own queens that may be her mother. QN-06: the same queens for the father's source. */
    val mothers: List<QueenOption> = emptyList(),
    /** QN-10: the form assigns the new queen to a colony. */
    val assigning: Boolean = false,
    /** QN-13: the queen the colony has now, who leaves it for the new one, or null. */
    val previousQueen: QueenOption? = null,
    /** QN-13: what became of her; null keeps her status. */
    val previousStatus: QueenStatus? = QueenStatus.REPLACED,
    val today: LocalDate,
    val errors: Map<QueenField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    /** The screen should close: saved, deleted, or the queen no longer exists. */
    val closed: Boolean = false,
)

/** Adds a queen when [id] is null, from [colonyId] heading that colony (QN-10), otherwise changes or deletes her (LF-13). */
@HiltViewModel(assistedFactory = QueenEditViewModel.Factory::class)
class QueenEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("colonyId") private val colonyId: UUID?,
    private val queens: QueenRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("id") id: UUID?, @Assisted("colonyId") colonyId: UUID?): QueenEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(
        QueenEditState(
            isNew = id == null,
            loading = true,
            form = QueenForm(from = today.takeIf { colonyId != null && id == null }),
            years = queenYearOptions(today.year, stored = null),
            assigning = colonyId != null && id == null,
            today = today,
        ),
    )
    val state: StateFlow<QueenEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val all = queens.observeAll().first()
            val queen = id?.let { wanted -> all.firstOrNull { it.meta.id == wanted } }
            val mothers = all.filter { id == null || Queens.isAllowedMother(id, it.meta.id, all) }.map { it.option() }
            // QN-13: the colony's queen leaves it for the new one, so the form asks what became of her.
            val previous = colonyId?.takeIf { id == null }?.let { colony ->
                Queens.current(colony, queens.observeAssignments().first())?.let { current -> all.firstOrNull { it.meta.id == current.queenId } }
            }?.option()
            _state.update {
                when {
                    id != null && queen == null -> it.copy(loading = false, closed = true)
                    queen != null -> it.copy(loading = false, form = queen.toForm(), years = queenYearOptions(today.year, queen.year), mothers = mothers)
                    else -> it.copy(loading = false, mothers = mothers, previousQueen = previous)
                }
            }
        }
    }

    /** QN-03: a changed status takes today as its date, which the beekeeper can change. */
    fun update(form: QueenForm) = _state.update {
        val statusChanged = form.status != it.form.status && form.statusDate == it.form.statusDate
        it.copy(form = if (statusChanged) form.copy(statusDate = today) else form)
    }

    fun save() {
        val form = _state.value.form
        val input = form.toInput()
        viewModelScope.launch {
            val result = when {
                id != null -> queens.update(id, input)
                colonyId != null -> queens.create(input, QueenPlacing(colonyId, form.from ?: today, _state.value.previousStatus))
                else -> queens.create(input)
            }
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    fun selectPreviousStatus(status: QueenStatus?) = _state.update { it.copy(previousStatus = status) }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = id != null) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        val id = id ?: return
        viewModelScope.launch {
            queens.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }
}

private fun QueenForm.toInput() = QueenInput(
    studbookNumber = number, year = year, marked = marked, clipped = clipped, breed = breed, line = line, origin = origin,
    status = status, statusDate = statusDate, motherId = motherId, motherText = motherText, father = father,
    fatherQueenId = fatherQueenId, fatherText = fatherText, mating = mating, matingPlace = matingPlace, matingDate = matingDate, notes = notes,
)

private fun Queen.toForm() = QueenForm(
    year = year, number = studbookNumber.orEmpty(), marked = marked == true, clipped = clipped == true, breed = breed, line = line.orEmpty(),
    origin = origin, status = status, statusDate = statusDate, motherId = motherId, motherText = motherText.orEmpty(), father = father,
    fatherQueenId = fatherQueenId, fatherText = fatherText.orEmpty(), mating = mating, matingPlace = matingPlace.orEmpty(),
    matingDate = matingDate, notes = notes.orEmpty(),
)

private fun Set<ValidationError>.toFieldErrors(): Map<QueenField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.QUEEN_YEAR_OR_NUMBER_MISSING, ValidationError.QUEEN_YEAR_OUT_OF_RANGE -> QueenField.YEAR to error
        ValidationError.QUEEN_NUMBER_TOO_LONG, ValidationError.QUEEN_NUMBER_TAKEN -> QueenField.NUMBER to error
        ValidationError.QUEEN_TEXT_TOO_LONG -> QueenField.TEXT to error
        ValidationError.QUEEN_MOTHER_TWICE, ValidationError.QUEEN_MOTHER_CYCLE -> QueenField.MOTHER to error
        ValidationError.QUEEN_FATHER_TWICE -> QueenField.FATHER to error
        // The date fields offer no later day; a date in the future can only come with the status date or the mating.
        ValidationError.DATE_IN_FUTURE -> QueenField.STATUS_DATE to error
        ValidationError.END_BEFORE_START, ValidationError.COLONY_NOT_FOUND -> QueenField.FROM to error
        else -> null
    }
}.toMap()
