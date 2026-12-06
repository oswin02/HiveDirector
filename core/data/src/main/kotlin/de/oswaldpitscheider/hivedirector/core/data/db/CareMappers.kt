package de.oswaldpitscheider.hivedirector.core.data.db

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.orNullIfZero
import java.time.LocalTime

// Domain record ↔ table row. syncedVersion is device-local and exists only in the row.

fun Template.toEntity(syncedVersion: Int?): TemplateEntity {
    val treatment = content as? TemplateContent.Treatment
    val task = content as? TemplateContent.Task
    val inspection = content as? TemplateContent.Inspection
    val feeding = content as? TemplateContent.Feeding
    return TemplateEntity(
        meta.toColumns(syncedVersion), kind.code, name, position, quickAction,
        treatment?.product ?: feeding?.product, treatment?.dose, treatment?.lengthDays, treatment?.withdrawalDays,
        task?.title, task?.dueInDays, task?.personId,
        inspection?.strength?.value, inspection?.broodFrames, inspection?.eggsSeen, inspection?.openBroodSeen,
        inspection?.cappedBroodSeen, inspection?.queenSeen, inspection?.queenCells?.code, inspection?.queenlessSuspected,
        inspection?.foodStores?.value, content.notes,
        inspection?.gentleness?.halves, inspection?.calmness?.halves, inspection?.swarmTendency?.halves,
        feeding?.feed?.code, feeding?.unit?.code, feeding?.amountMilli,
    )
}

fun TemplateEntity.toDomain() = Template(
    meta.toDomain(), name, position, quickAction,
    when (decode(kind, "template kind", TemplateKind::fromCode)) {
        TemplateKind.TREATMENT -> TemplateContent.Treatment(checkNotNull(product), dose, lengthDays, withdrawalDays, notes)
        TemplateKind.TASK -> TemplateContent.Task(checkNotNull(title), dueInDays ?: 0, personId, notes)
        TemplateKind.INSPECTION -> TemplateContent.Inspection(
            strength?.let(::Scale1to5), broodFrames, eggsSeen, openBroodSeen, cappedBroodSeen, queenSeen,
            queenCells?.let { decode(it, "queen cells", QueenCells::fromCode) }, queenlessSuspected, foodStores?.let(::Scale1to5), notes,
            gentleness?.let(::TraitScore), calmness?.let(::TraitScore), swarmTendency?.let(::TraitScore),
        )
        TemplateKind.FEEDING -> TemplateContent.Feeding(
            decode(checkNotNull(feed), "feed", FeedKind::fromCode), unit?.let { decode(it, "feed unit", FeedUnit::fromCode) }, product, amountMilli, notes,
        )
    },
)

fun CalendarEvent.toEntity(syncedVersion: Int?) =
    CalendarEventEntity(meta.toColumns(syncedVersion), title, startDate, endDate, startTime?.toString(), apiaryId, colonyId, notes)

fun CalendarEventEntity.toDomain() =
    CalendarEvent(meta.toDomain(), title, startDate, endDate, startTime?.let(LocalTime::parse), apiaryId, colonyId, notes)

fun Feeding.toEntity(syncedVersion: Int?) = FeedingEntity(
    meta.toColumns(syncedVersion), colonyId, hiveId, date, feed.code, unit.code, product, amountMilli, personId, notes,
)

fun FeedingEntity.toDomain() = Feeding(
    meta.toDomain(), colonyId, hiveId, date, decode(feed, "feed", FeedKind::fromCode), decode(unit, "feed unit", FeedUnit::fromCode),
    product, amountMilli, personId, notes,
)

fun NeedleTest.toEntity(syncedVersion: Int?) = NeedleTestEntity(meta.toColumns(syncedVersion), colonyId, date, cellsTested, cellsCleared)

fun NeedleTestEntity.toDomain() = NeedleTest(meta.toDomain(), colonyId, date, cellsTested, cellsCleared)

fun SugarTest.toEntity(syncedVersion: Int?) = SugarTestEntity(meta.toColumns(syncedVersion), colonyId, date, grossWeightTenths, emptyWeightTenths, mites)

fun SugarTestEntity.toDomain() = SugarTest(meta.toDomain(), colonyId, date, grossWeightTenths, emptyWeightTenths, mites)

fun CombChange.toEntity(syncedVersion: Int?) = CombChangeEntity(
    meta.toColumns(syncedVersion), colonyId, hiveId, date,
    changes.combs.orNullIfZero(), changes.foundation.orNullIfZero(), changes.broodCombs.orNullIfZero(), changes.foodCombs.orNullIfZero(),
    changes.droneFrames.orNullIfZero(), changes.honeySupers.orNullIfZero(), droneBroodCut, personId, notes,
)

fun CombChangeEntity.toDomain() = CombChange(
    meta.toDomain(), colonyId, hiveId, date,
    CombChanges.of(combsChange, foundationChange, broodCombsChange, foodCombsChange, droneFramesChange, honeySupersChange), droneBroodCut, personId, notes,
)

fun Inspection.toEntity(syncedVersion: Int?) = InspectionEntity(
    meta.toColumns(syncedVersion), colonyId, hiveId, date, strength?.value, broodFrames, eggsSeen, openBroodSeen,
    cappedBroodSeen, queenSeen, queenCells?.code, queenlessSuspected, foodStores?.value, notes, personId,
    gentleness?.halves, calmness?.halves, swarmTendency?.halves,
)

fun InspectionEntity.toDomain() = Inspection(
    meta.toDomain(), colonyId, hiveId, date, strength?.let(::Scale1to5), broodFrames, eggsSeen, openBroodSeen,
    cappedBroodSeen, queenSeen, queenCells?.let { decode(it, "queen cells", QueenCells::fromCode) },
    queenlessSuspected, foodStores?.let(::Scale1to5), notes, personId,
    gentleness?.let(::TraitScore), calmness?.let(::TraitScore), swarmTendency?.let(::TraitScore),
)

fun Treatment.toEntity(syncedVersion: Int?) =
    TreatmentEntity(meta.toColumns(syncedVersion), colonyId, date, endDate, product, dose, withdrawalDays, notes, personId, purchaseId)

fun TreatmentEntity.toDomain() =
    Treatment(meta.toDomain(), colonyId, date, endDate, product, dose, withdrawalDays, notes, personId, purchaseId)

fun Attachment.toEntity(syncedVersion: Int?) =
    AttachmentEntity(meta.toColumns(syncedVersion), inspectionId, purchaseId, kind.code, hash, mimeType, sizeBytes, fileName, position, analysisId, bookingId, koerungId)

fun AttachmentEntity.toDomain() =
    Attachment(meta.toDomain(), inspectionId, purchaseId, checkNotNull(AttachmentKind.fromCode(kind)), hash, mimeType, sizeBytes, fileName, position, analysisId, bookingId, koerungId)

fun MedicinePurchase.toEntity(syncedVersion: Int?) =
    MedicinePurchaseEntity(meta.toColumns(syncedVersion), product, activeIngredient, batchNumber, purchasedOn, supplier, quantity, notes)

fun MedicinePurchaseEntity.toDomain() =
    MedicinePurchase(meta.toDomain(), product, activeIngredient, batchNumber, purchasedOn, supplier, quantity, notes)

fun Task.toEntity(syncedVersion: Int?) =
    TaskEntity(meta.toColumns(syncedVersion), colonyId, dueDate, title, notes, doneAt, apiaryId, personId, containerId, rearingSeriesId, rearingStep?.code)

fun TaskEntity.toDomain() = Task(
    meta.toDomain(), colonyId, dueDate, title, notes, doneAt, apiaryId, personId, containerId, rearingSeriesId,
    rearingStep?.let { decode(it, "rearing step", RearingStep::fromCode) },
)
