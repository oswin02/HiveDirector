package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.calculation.TemplateRecords
import de.oswaldpitscheider.hivedirector.core.model.repository.AppliedRecord
import de.oswaldpitscheider.hivedirector.core.model.repository.ApplyResult
import de.oswaldpitscheider.hivedirector.core.model.repository.SavedRecord
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateApplier
import de.oswaldpitscheider.hivedirector.core.model.repository.UndoResult
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import java.time.LocalDate
import java.util.UUID

/**
 * Applies templates to the in-memory repositories, like the Room implementation: a colony that is not in [colonies] gets
 * no record, and undo keeps a record whose version changed. There is no transaction.
 */
class FakeTemplateApplier(
    private val colonies: FakeColonyRepository,
    private val treatments: FakeTreatmentRepository = FakeTreatmentRepository(),
    private val tasks: FakeTaskRepository = FakeTaskRepository(),
    private val inspections: FakeInspectionRepository = FakeInspectionRepository(),
    private val feedings: FakeFeedingRepository = FakeFeedingRepository(),
) : TemplateApplier {

    override suspend fun apply(template: Template, colonyIds: List<UUID>, today: LocalDate, personId: UUID?, withdrawalDays: Int?, purchaseId: UUID?): ApplyResult {
        val content = template.content
        if (content is TemplateContent.Treatment && content.withdrawalDays == null && withdrawalDays == null) {
            return ApplyResult.NeedsWithdrawalDays
        }
        val saved = mutableListOf<AppliedRecord>()
        val notSaved = mutableListOf<UUID>()
        colonyIds.forEach { colonyId ->
            val made = if (colonies.colonies.value.none { it.meta.id == colonyId }) null else create(content, colonyId, today, personId, withdrawalDays, purchaseId)
            if (made == null) notSaved += colonyId else saved += AppliedRecord(colonyId, made.first, made.second)
        }
        return ApplyResult.Done(saved, notSaved)
    }

    private suspend fun create(content: TemplateContent, colonyId: UUID, today: LocalDate, personId: UUID?, withdrawalDays: Int?, purchaseId: UUID?): Pair<SavedRecord, Int>? =
        when (content) {
            is TemplateContent.Treatment -> {
                val input = TemplateRecords.treatment(content, colonyId, today, personId)
                (treatments.create(input.copy(withdrawalDays = input.withdrawalDays ?: withdrawalDays, purchaseId = purchaseId)) as? WriteResult.Saved)
                    ?.value?.let { SavedRecord.Treatment(it.meta.id) to it.meta.version }
            }
            is TemplateContent.Task ->
                (tasks.create(TemplateRecords.task(content, colonyId, today)) as? WriteResult.Saved)
                    ?.value?.let { SavedRecord.Task(it.meta.id) to it.meta.version }
            is TemplateContent.Inspection ->
                (inspections.create(TemplateRecords.inspection(content, colonyId, today, personId)) as? WriteResult.Saved)
                    ?.value?.let { SavedRecord.Inspection(it.meta.id) to it.meta.version }
            is TemplateContent.Feeding ->
                (feedings.create(TemplateRecords.feeding(content, colonyId, today, personId)) as? WriteResult.Saved)
                    ?.value?.let { SavedRecord.Feeding(it.meta.id) to it.meta.version }
        }

    override suspend fun undo(records: List<AppliedRecord>): UndoResult {
        val removed = mutableListOf<AppliedRecord>()
        val kept = mutableListOf<AppliedRecord>()
        records.forEach { applied ->
            val version = when (val record = applied.record) {
                is SavedRecord.Treatment -> treatments.treatments.value.find { it.meta.id == record.id }?.meta?.version
                is SavedRecord.Task -> tasks.tasks.value.find { it.meta.id == record.id }?.meta?.version
                is SavedRecord.Inspection -> inspections.inspections.value.find { it.meta.id == record.id }?.meta?.version
                is SavedRecord.Feeding -> feedings.feedings.value.find { it.meta.id == record.id }?.meta?.version
            } ?: return@forEach
            if (version != applied.version) {
                kept += applied
            } else {
                when (val record = applied.record) {
                    is SavedRecord.Treatment -> treatments.delete(record.id)
                    is SavedRecord.Task -> tasks.delete(record.id)
                    is SavedRecord.Inspection -> inspections.delete(record.id)
                    is SavedRecord.Feeding -> feedings.delete(record.id)
                }
                removed += applied
            }
        }
        return UndoResult(removed, kept)
    }
}
