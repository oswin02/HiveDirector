package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.BreedingAssessments
import de.oswaldpitscheider.hivedirector.core.model.calculation.WinterHardiness
import de.oswaldpitscheider.hivedirector.core.model.repository.BreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.BreedingAssessmentInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.parseWholeNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The form fields of an assessment as typed or picked: scores in half points, bee streets as text (BT-06). */
data class AssessmentForm(
    val year: Int,
    val springDevelopment: Int? = null,
    val earlyFlowStrength: Int? = null,
    val winteringIn: String = "",
    val winteringOut: String = "",
)

enum class AssessmentField { YEAR, WINTERING_IN, WINTERING_OUT, SCORE }

/**
 * What the beekeeper records now (BT-06): the fields are measured at different times of the year. [ALL] shows every field,
 * to correct a saved assessment.
 */
enum class AssessmentStep { ALL, SPRING, IN, OUT }

data class AssessmentEditState(
    val isNew: Boolean,
    val step: AssessmentStep = AssessmentStep.ALL,
    val loading: Boolean = false,
    val form: AssessmentForm,
    /** BT-07: while both bee street numbers are valid and the in-wintering is not 0. */
    val hardiness: WinterHardiness? = null,
    /** The years to pick from for a new assessment, newest first. */
    val years: List<Int> = emptyList(),
    val errors: Map<AssessmentField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
)

/** BT-06: adds the assessment of [colonyId], or changes or deletes the assessment [id]. */
@HiltViewModel(assistedFactory = AssessmentEditViewModel.Factory::class)
class AssessmentEditViewModel @AssistedInject constructor(
    @Assisted("id") private val id: UUID?,
    @Assisted("colonyId") private val colonyId: UUID?,
    @Assisted private val step: AssessmentStep,
    @Assisted("year") year: Int?,
    private val assessments: BreedingAssessmentRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("id") id: UUID?,
            @Assisted("colonyId") colonyId: UUID?,
            step: AssessmentStep,
            @Assisted("year") year: Int?,
        ): AssessmentEditViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val _state = MutableStateFlow(
        AssessmentEditState(
            isNew = id == null,
            step = step,
            loading = id != null || (step != AssessmentStep.ALL && colonyId != null),
            form = AssessmentForm(year = year ?: today.year),
            years = (today.year downTo today.year - YEARS_BACK).toList(),
        ),
    )
    val state: StateFlow<AssessmentEditState> = _state.asStateFlow()

    /** The assessment that is changed: the one opened, or the one of the year that a way finds for the colony (BT-06). */
    private var target: UUID? = id

    init {
        if (id != null) {
            viewModelScope.launch { show(assessments.observe(id).first()) }
        } else if (step != AssessmentStep.ALL && colonyId != null) {
            val wanted = year ?: today.year
            viewModelScope.launch {
                val found = assessments.observeAll().first().find { it.colonyId == colonyId && it.year == wanted }
                target = found?.meta?.id
                if (found == null) _state.update { it.copy(loading = false) } else show(found)
            }
        }
    }

    private fun show(saved: BreedingAssessment?) = _state.update {
        if (saved == null) it.copy(loading = false, closed = true)
        else {
            val form = AssessmentForm(
                saved.year, saved.springDevelopment?.halves, saved.earlyFlowStrength?.halves,
                saved.winteringIn?.toString().orEmpty(), saved.winteringOut?.toString().orEmpty(),
            )
            it.copy(loading = false, isNew = false, form = form, hardiness = hardinessOf(form))
        }
    }

    fun update(form: AssessmentForm) = _state.update { it.copy(form = form, hardiness = hardinessOf(form)) }

    fun save() {
        val form = _state.value.form
        val streetsIn = parseWholeNumber(form.winteringIn)
        val streetsOut = parseWholeNumber(form.winteringOut)
        val errors = buildMap {
            streetsError(streetsIn)?.let { put(AssessmentField.WINTERING_IN, it) }
            streetsError(streetsOut)?.let { put(AssessmentField.WINTERING_OUT, it) }
        }
        if (errors.isNotEmpty()) return _state.update { it.copy(errors = errors) }
        val input = BreedingAssessmentInput(
            colonyId = colonyId ?: UUID(0, 0),
            year = form.year,
            springDevelopment = form.springDevelopment,
            earlyFlowStrength = form.earlyFlowStrength,
            winteringIn = (streetsIn as Validated.Valid).value,
            winteringOut = (streetsOut as Validated.Valid).value,
        )
        viewModelScope.launch {
            val result = target?.let { assessments.update(it, input) } ?: assessments.create(input.copy(colonyId = checkNotNull(colonyId)))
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
            assessments.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    /** Both fields are checked at once, so the beekeeper sees every wrong number in one go. */
    private fun streetsError(parsed: Validated<Int?>): ValidationError? = when {
        parsed is Validated.Invalid -> parsed.errors.first()
        (parsed as Validated.Valid).value.let { it != null && it !in BreedingAssessment.STREETS } -> ValidationError.ASSESSMENT_STREETS_OUT_OF_RANGE
        else -> null
    }

    private fun hardinessOf(form: AssessmentForm): WinterHardiness? {
        val streetsIn = (parseWholeNumber(form.winteringIn) as? Validated.Valid)?.value
        val streetsOut = (parseWholeNumber(form.winteringOut) as? Validated.Valid)?.value
        return BreedingAssessments.winterHardiness(streetsIn, streetsOut)
    }

    private companion object {
        /** The year of a new assessment is picked from this year back to this many years ago. */
        const val YEARS_BACK = 5
    }
}

private fun Set<ValidationError>.toFieldErrors(): Map<AssessmentField, ValidationError> = mapNotNull { error ->
    when (error) {
        ValidationError.ASSESSMENT_YEAR_OUT_OF_RANGE, ValidationError.ASSESSMENT_YEAR_TAKEN, ValidationError.COLONY_NOT_FOUND -> AssessmentField.YEAR to error
        ValidationError.ASSESSMENT_STREETS_OUT_OF_RANGE -> AssessmentField.WINTERING_IN to error
        ValidationError.TRAIT_OUT_OF_RANGE -> AssessmentField.SCORE to error
        else -> null
    }
}.toMap()
