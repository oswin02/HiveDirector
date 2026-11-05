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
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.QuickActions
import de.oswaldpitscheider.hivedirector.core.model.calculation.TemplateRecords
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/** The record a quick action saved, so "Undo" can delete it again (TP-11). */
sealed interface SavedRecord {
    val id: UUID

    data class Treatment(override val id: UUID) : SavedRecord

    data class Task(override val id: UUID) : SavedRecord

    data class Inspection(override val id: UUID) : SavedRecord
}

/** What a tap on a quick action led to; shown once. */
sealed interface QuickActionOutcome {
    /** TP-11: saved at once. */
    data class Saved(val templateName: String, val record: SavedRecord) : QuickActionOutcome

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
    private val treatments: TreatmentRepository,
    private val tasks: TaskRepository,
    private val inspections: InspectionRepository,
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
            outcome.value = when (val content = template.content) {
                is TemplateContent.Treatment ->
                    if (content.withdrawalDays == null) {
                        QuickActionOutcome.OpenTreatmentForm(template.meta.id)
                    } else {
                        saved(template, treatments.create(TemplateRecords.treatment(content, colonyId, today, me))) { SavedRecord.Treatment(it.meta.id) }
                    }
                is TemplateContent.Task ->
                    saved(template, tasks.create(TemplateRecords.task(content, colonyId, today))) { SavedRecord.Task(it.meta.id) }
                is TemplateContent.Inspection ->
                    saved(template, inspections.create(TemplateRecords.inspection(content, colonyId, today, me))) { SavedRecord.Inspection(it.meta.id) }
            }
        }
    }

    /** TP-11: deletes the record a quick action saved. */
    fun undo(record: SavedRecord) {
        viewModelScope.launch {
            when (record) {
                is SavedRecord.Treatment -> treatments.delete(record.id)
                is SavedRecord.Task -> tasks.delete(record.id)
                is SavedRecord.Inspection -> inspections.delete(record.id)
            }
            outcome.update { null }
        }
    }

    /** The message is shown once. */
    fun consumeOutcome() = outcome.update { null }

    private fun <T> saved(template: Template, result: WriteResult<T>, record: (T) -> SavedRecord): QuickActionOutcome = when (result) {
        is WriteResult.Saved -> QuickActionOutcome.Saved(template.name, record(result.value))
        else -> QuickActionOutcome.Failed(template.name)
    }
}
