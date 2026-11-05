package de.oswaldpitscheider.hivedirector.feature.templates.quick

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.QuickActions
import de.oswaldpitscheider.hivedirector.core.model.repository.AppliedRecord
import de.oswaldpitscheider.hivedirector.core.model.repository.ApplyResult
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateApplier
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** What a tap on a quick action led to; shown once. */
sealed interface QuickActionOutcome {
    /** TP-11: saved at once; [record] takes it back. */
    data class Saved(val templateName: String, val record: AppliedRecord) : QuickActionOutcome

    /** TP-11: a treatment without withdrawal days opens the treatment form filled from the template. */
    data class OpenTreatmentForm(val templateId: UUID) : QuickActionOutcome

    /** The record could not be saved. */
    data class Failed(val templateName: String) : QuickActionOutcome
}

data class QuickActionsState(
    val actions: QuickActions = QuickActions(emptyList(), emptyList()),
    val outcome: QuickActionOutcome? = null,
)

/** The quick actions of an active colony's detail (TP-10, TP-11). */
@HiltViewModel(assistedFactory = QuickActionsViewModel.Factory::class)
class QuickActionsViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    templates: TemplateRepository,
    colonies: ColonyRepository,
    private val applier: TemplateApplier,
    private val settings: SettingsRepository,
    private val clock: Clock,
    private val zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): QuickActionsViewModel
    }

    private val outcome = MutableStateFlow<QuickActionOutcome?>(null)

    /** Only an active colony has quick actions (TP-10). */
    val state: StateFlow<QuickActionsState> = combine(templates.observeAll(), colonies.observe(colonyId), outcome) { all, colony, outcome ->
        val actions = if (colony?.status == ColonyStatus.ACTIVE) QuickActions.of(all) else QuickActions(emptyList(), emptyList())
        QuickActionsState(actions, outcome)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, QuickActionsState())

    /** TP-11: saves the record of [template] at once, or asks for the withdrawal days of a treatment without them. */
    fun run(template: Template) {
        viewModelScope.launch {
            val today = clock.now().atZone(zones.zone()).toLocalDate()
            val me = settings.myPerson.first()
            outcome.value = when (val result = applier.apply(template, listOf(colonyId), today, me)) {
                ApplyResult.NeedsWithdrawalDays -> QuickActionOutcome.OpenTreatmentForm(template.meta.id)
                is ApplyResult.Done -> result.saved.singleOrNull()
                    ?.let { QuickActionOutcome.Saved(template.name, it) } ?: QuickActionOutcome.Failed(template.name)
            }
        }
    }

    /** TP-11: deletes the record a quick action saved. */
    fun undo(record: AppliedRecord) {
        viewModelScope.launch {
            applier.undo(listOf(record))
            outcome.update { null }
        }
    }

    /** The message is shown once. */
    fun consumeOutcome() = outcome.update { null }
}
