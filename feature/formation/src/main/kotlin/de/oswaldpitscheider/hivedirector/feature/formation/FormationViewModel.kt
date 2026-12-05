package de.oswaldpitscheider.hivedirector.feature.formation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyFormationInput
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

/** CF-13: what of a saved formation can change, as typed. */
data class FormationChangeForm(
    val date: LocalDate? = null,
    val broodFrames: String = "",
    val foodFrames: String = "",
    val source: String = "",
    val notes: String = "",
)

enum class FormationPageField { DATE, FRAMES, SOURCE }

data class FormationPageState(
    /** The latest date that can be picked. */
    val today: LocalDate,
    val loading: Boolean = true,
    val formation: ColonyFormation? = null,
    val form: FormationChangeForm = FormationChangeForm(),
    /** Null for a mother colony that is deleted (CF-11) or not known. */
    val motherName: String? = null,
    val colonyName: String? = null,
    val queen: QueenChoice? = null,
    val errors: Map<FormationPageField, ValidationError> = emptyMap(),
    val confirmingDelete: Boolean = false,
    val closed: Boolean = false,
)

/** CF-13: the page of a saved formation: change the date, the combs, the source and the notes, or delete it. */
@HiltViewModel(assistedFactory = FormationViewModel.Factory::class)
class FormationViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val formations: ColonyFormationRepository,
    colonies: ColonyRepository,
    queens: QueenRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): FormationViewModel
    }

    private val _state = MutableStateFlow(FormationPageState(today = clock.now().atZone(zones.zone()).toLocalDate()))
    val state: StateFlow<FormationPageState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val formation = formations.observe(id).first()
            if (formation == null) {
                _state.update { it.copy(loading = false, closed = true) }
                return@launch
            }
            val names = colonies.observeDisplayNames().first()
            val queen = formation.queenId?.let { queens.observe(it).first() }
            _state.update {
                it.copy(
                    loading = false,
                    formation = formation,
                    form = FormationChangeForm(
                        formation.date, formation.broodFrames?.toString().orEmpty(), formation.foodFrames?.toString().orEmpty(),
                        formation.source.orEmpty(), formation.notes.orEmpty(),
                    ),
                    motherName = formation.motherColonyId?.let(names::get),
                    colonyName = names[formation.colonyId],
                    queen = queen?.let { q -> QueenChoice(q.meta.id, q.year, q.studbookNumber) },
                )
            }
        }
    }

    fun update(form: FormationChangeForm) = _state.update { it.copy(form = form, errors = emptyMap()) }

    fun save() {
        val s = _state.value
        val saved = s.formation ?: return
        val form = s.form
        val errors = linkedMapOf<FormationPageField, ValidationError>()
        if (form.date == null) errors[FormationPageField.DATE] = ValidationError.DATE_IN_FUTURE
        val brood = frames(form.broodFrames, saved.kind.isSplit, errors)
        val food = frames(form.foodFrames, saved.kind.isSplit, errors)
        if (errors.isNotEmpty()) return _state.update { it.copy(errors = errors) }
        val input = ColonyFormationInput(
            kind = saved.kind,
            date = checkNotNull(form.date),
            motherColonyId = saved.motherColonyId,
            broodFrames = brood,
            foodFrames = food,
            queenGiven = saved.queenGiven,
            queenId = saved.queenId,
            source = form.source,
            notes = form.notes,
        )
        viewModelScope.launch {
            val result = formations.update(id, input)
            _state.update {
                when (result) {
                    is WriteResult.Rejected -> it.copy(errors = result.errors.toFieldErrors())
                    is WriteResult.Saved, WriteResult.NotFound -> it.copy(errors = emptyMap(), closed = true)
                }
            }
        }
    }

    fun requestDelete() = _state.update { it.copy(confirmingDelete = true) }

    fun dismissDelete() = _state.update { it.copy(confirmingDelete = false) }

    fun confirmDelete() {
        viewModelScope.launch {
            formations.delete(id)
            _state.update { it.copy(confirmingDelete = false, closed = true) }
        }
    }

    private fun frames(text: String, asked: Boolean, errors: MutableMap<FormationPageField, ValidationError>): Int? {
        if (!asked) return null
        return when (val parsed = parseWholeNumber(text)) {
            is Validated.Valid -> parsed.value
            is Validated.Invalid -> {
                errors[FormationPageField.FRAMES] = parsed.errors.first()
                null
            }
        }
    }
}

private fun Set<ValidationError>.toFieldErrors(): Map<FormationPageField, ValidationError> = buildMap {
    for (error in this@toFieldErrors) {
        when (error) {
            ValidationError.DATE_IN_FUTURE -> put(FormationPageField.DATE, error)
            ValidationError.FORMATION_FRAMES_OUT_OF_RANGE -> put(FormationPageField.FRAMES, error)
            ValidationError.FORMATION_SOURCE_TOO_LONG -> put(FormationPageField.SOURCE, error)
            else -> Unit
        }
    }
}
