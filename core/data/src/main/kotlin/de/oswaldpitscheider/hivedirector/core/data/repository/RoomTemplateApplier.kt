package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.calculation.TemplateRecords
import de.oswaldpitscheider.hivedirector.core.model.repository.AppliedRecord
import de.oswaldpitscheider.hivedirector.core.model.repository.ApplyResult
import de.oswaldpitscheider.hivedirector.core.model.repository.FeedingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SavedRecord
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TemplateApplier
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.UndoResult
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class RoomTemplateApplier @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val treatments: TreatmentRepository,
    private val tasks: TaskRepository,
    private val inspections: InspectionRepository,
    private val feedings: FeedingRepository,
) : TemplateApplier {

    override suspend fun apply(template: Template, colonyIds: List<UUID>, today: LocalDate, personId: UUID?, withdrawalDays: Int?, purchaseId: UUID?): ApplyResult {
        val content = template.content
        if (content is TemplateContent.Treatment && content.withdrawalDays == null && withdrawalDays == null) {
            return ApplyResult.NeedsWithdrawalDays
        }
        return db.withTransaction {
            val saved = mutableListOf<AppliedRecord>()
            val notSaved = mutableListOf<UUID>()
            colonyIds.forEach { colonyId ->
                val made = create(content, colonyId, today, personId, withdrawalDays, purchaseId)
                if (made == null) notSaved += colonyId else saved += AppliedRecord(colonyId, made.first, made.second)
            }
            ApplyResult.Done(saved, notSaved)
        }
    }

    /** The record and its version, or null when the colony cannot get one. */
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

    override suspend fun undo(records: List<AppliedRecord>): UndoResult = db.withTransaction {
        val removed = mutableListOf<AppliedRecord>()
        val kept = mutableListOf<AppliedRecord>()
        records.forEach { applied ->
            // A record deleted meanwhile is gone already.
            val version = currentVersion(applied.record) ?: return@forEach
            if (version != applied.version) {
                kept += applied
            } else {
                delete(applied.record)
                removed += applied
            }
        }
        UndoResult(removed, kept)
    }

    private suspend fun currentVersion(record: SavedRecord): Int? = when (record) {
        is SavedRecord.Treatment -> treatments.observe(record.id).first()?.meta?.version
        is SavedRecord.Task -> tasks.observe(record.id).first()?.meta?.version
        is SavedRecord.Inspection -> inspections.observe(record.id).first()?.meta?.version
        is SavedRecord.Feeding -> feedings.observe(record.id).first()?.meta?.version
    }

    private suspend fun delete(record: SavedRecord) {
        when (record) {
            is SavedRecord.Treatment -> treatments.delete(record.id)
            is SavedRecord.Task -> tasks.delete(record.id)
            is SavedRecord.Inspection -> inspections.delete(record.id)
            is SavedRecord.Feeding -> feedings.delete(record.id)
        }
    }
}
