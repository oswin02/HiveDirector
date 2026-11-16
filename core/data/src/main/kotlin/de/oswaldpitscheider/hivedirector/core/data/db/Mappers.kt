package de.oswaldpitscheider.hivedirector.core.data.db

import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.Treatment

// Domain record ↔ table row. syncedVersion is device-local and exists only in the row.

private fun RecordMeta.toColumns(syncedVersion: Int?) =
    MetaColumns(id, version, updatedAt, updatedBy, deletedAt, syncedVersion)

internal fun MetaColumns.toDomain() = RecordMeta(id, version, updatedAt, updatedBy, deletedAt)

/** Codes in the database are written by this app, so an unknown one is a programming error. */
private fun <T> decode(code: String, kind: String, fromCode: (String) -> T?): T =
    checkNotNull(fromCode(code)) { "Unknown $kind code in the database: '$code'" }

fun Apiary.toEntity(syncedVersion: Int?) =
    ApiaryEntity(meta.toColumns(syncedVersion), name, locationText, latitude, longitude, notes, contactId)

fun ApiaryEntity.toDomain() = Apiary(meta.toDomain(), name, locationText, latitude, longitude, notes, contactId)

fun Contact.toEntity(syncedVersion: Int?) = ContactEntity(meta.toColumns(syncedVersion), name, phone, notes)

fun ContactEntity.toDomain() = Contact(meta.toDomain(), name, phone, notes)

/** The apiary is not stored with the hive; it comes from the open stay (WA-11). */
fun Hive.toEntity(syncedVersion: Int?) =
    HiveEntity(meta.toColumns(syncedVersion), number.value, name, status.code, notes, type?.code, ownTypeId)

fun HiveWithApiary.toDomain() = hive.toDomain(currentApiaryId)

/** [apiaryId] is the apiary of the hive's open stay; the sync reads hives without it. */
fun HiveEntity.toDomain(apiaryId: UUID? = null) = Hive(
    meta.toDomain(), HiveNumber(number), name, apiaryId, decode(status, "hive status", HiveStatus::fromCode), notes,
    type?.let { decode(it, "hive type", HiveType::fromCode) }, ownTypeId,
)

fun OwnHiveType.toEntity(syncedVersion: Int?) = OwnHiveTypeEntity(
    meta.toColumns(syncedVersion), name, colour.code, removalAllowed, combWeight?.value, prefix, labelSize?.widthMm, labelSize?.heightMm,
)

fun OwnHiveTypeEntity.toDomain() = OwnHiveType(
    meta.toDomain(), name, decode(colour, "label colour", LabelColour::fromCode), removalAllowed, combWeightGrams?.let(::Grams),
    prefix, labelSize(labelWidthMm, labelHeightMm),
)

/** HT-13: both sides or no size. */
private fun labelSize(width: Int?, height: Int?): LabelSize? = if (width != null && height != null) LabelSize(width, height) else null

fun HarvestExtraction.toEntity(syncedVersion: Int?) = HarvestExtractionEntity(meta.toColumns(syncedVersion), batchId, date, personId, amount.value, waterMilli)

fun HarvestExtractionEntity.toDomain() = HarvestExtraction(meta.toDomain(), batchId, date, personId, Grams(amountGrams), waterMilli)

fun HarvestRemoval.toEntity(syncedVersion: Int?) = HarvestRemovalEntity(
    meta.toColumns(syncedVersion), colonyId, date, combs, amount?.value, amountEntered, honeyType, personId, extractionId,
)

fun HarvestRemovalEntity.toDomain() = HarvestRemoval(
    meta.toDomain(), colonyId, date, combs, amountGrams?.let(::Grams), amountEntered, honeyType, personId, extractionId,
)

fun HiveTypeSetting.toEntity(syncedVersion: Int?) = HiveTypeSettingEntity(
    meta.toColumns(syncedVersion), code.code, name, colour?.code, removalAllowed, combWeight?.value, prefix, labelSize?.widthMm, labelSize?.heightMm,
)

fun HiveTypeSettingEntity.toDomain() = HiveTypeSetting(
    meta.toDomain(), decode(code, "hive type", HiveType::fromCode), name, colour?.let { decode(it, "label colour", LabelColour::fromCode) },
    removalAllowed, combWeightGrams?.let(::Grams), prefix, labelSize(labelWidthMm, labelHeightMm),
)

fun Template.toEntity(syncedVersion: Int?): TemplateEntity {
    val treatment = content as? TemplateContent.Treatment
    val task = content as? TemplateContent.Task
    val inspection = content as? TemplateContent.Inspection
    return TemplateEntity(
        meta.toColumns(syncedVersion), kind.code, name, position, quickAction,
        treatment?.product, treatment?.dose, treatment?.lengthDays, treatment?.withdrawalDays,
        task?.title, task?.dueInDays, task?.personId,
        inspection?.strength?.value, inspection?.broodFrames, inspection?.eggsSeen, inspection?.openBroodSeen,
        inspection?.cappedBroodSeen, inspection?.queenSeen, inspection?.queenCells?.code, inspection?.queenlessSuspected,
        inspection?.foodStores?.value, content.notes,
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
        )
    },
)

fun Colony.toEntity(syncedVersion: Int?) = ColonyEntity(
    meta.toColumns(syncedVersion), name, origin?.code, originNotes, queenYear, queenMarked, queenNotes,
    status.code, inspectionIntervalDays, notes,
)

fun ColonyEntity.toDomain() = Colony(
    meta.toDomain(), name, origin?.let { decode(it, "colony origin", ColonyOrigin::fromCode) }, originNotes,
    queenYear, queenMarked, queenNotes, decode(status, "colony status", ColonyStatus::fromCode),
    inspectionIntervalDays, notes,
)

fun ColonyPlacement.toEntity(syncedVersion: Int?) =
    ColonyPlacementEntity(meta.toColumns(syncedVersion), colonyId, hiveId, from, to)

fun ColonyPlacementEntity.toDomain() = ColonyPlacement(meta.toDomain(), colonyId, hiveId, fromDate, toDate)

fun Inspection.toEntity(syncedVersion: Int?) = InspectionEntity(
    meta.toColumns(syncedVersion), colonyId, hiveId, date, strength?.value, broodFrames, eggsSeen, openBroodSeen,
    cappedBroodSeen, queenSeen, queenCells?.code, queenlessSuspected, foodStores?.value, notes, personId,
)

fun InspectionEntity.toDomain() = Inspection(
    meta.toDomain(), colonyId, hiveId, date, strength?.let(::Scale1to5), broodFrames, eggsSeen, openBroodSeen,
    cappedBroodSeen, queenSeen, queenCells?.let { decode(it, "queen cells", QueenCells::fromCode) },
    queenlessSuspected, foodStores?.let(::Scale1to5), notes, personId,
)

fun Treatment.toEntity(syncedVersion: Int?) =
    TreatmentEntity(meta.toColumns(syncedVersion), colonyId, date, endDate, product, dose, withdrawalDays, notes, personId, purchaseId)

fun TreatmentEntity.toDomain() =
    Treatment(meta.toDomain(), colonyId, date, endDate, product, dose, withdrawalDays, notes, personId, purchaseId)

fun Attachment.toEntity(syncedVersion: Int?) =
    AttachmentEntity(meta.toColumns(syncedVersion), inspectionId, purchaseId, kind.code, hash, mimeType, sizeBytes, fileName, position, analysisId)

fun AttachmentEntity.toDomain() =
    Attachment(meta.toDomain(), inspectionId, purchaseId, checkNotNull(AttachmentKind.fromCode(kind)), hash, mimeType, sizeBytes, fileName, position, analysisId)

fun MedicinePurchase.toEntity(syncedVersion: Int?) =
    MedicinePurchaseEntity(meta.toColumns(syncedVersion), product, activeIngredient, batchNumber, purchasedOn, supplier, quantity, notes)

fun MedicinePurchaseEntity.toDomain() =
    MedicinePurchase(meta.toDomain(), product, activeIngredient, batchNumber, purchasedOn, supplier, quantity, notes)

fun Vehicle.toEntity(syncedVersion: Int?) = VehicleEntity(meta.toColumns(syncedVersion), name, plate, active)

fun VehicleEntity.toDomain() = Vehicle(meta.toDomain(), name, plate, active)

fun TimeEntry.toEntity(syncedVersion: Int?) =
    TimeEntryEntity(meta.toColumns(syncedVersion), personId, date, durationMinutes, activity.code, apiaryId, colonyId, notes)

fun TimeEntryEntity.toDomain() =
    TimeEntry(meta.toDomain(), personId, date, durationMinutes, checkNotNull(ActivityType.fromCode(activity)), apiaryId, colonyId, notes)

fun Trip.toEntity(syncedVersion: Int?) =
    TripEntity(meta.toColumns(syncedVersion), personId, vehicleId, date, distanceKm, startKm, endKm, fromApiaryId, fromText, toApiaryId, toText, purpose)

fun TripEntity.toDomain() =
    Trip(meta.toDomain(), personId, vehicleId, date, distanceKm, startKm, endKm, fromApiaryId, fromText, toApiaryId, toText, purpose)

fun HarvestBatch.toEntity(syncedVersion: Int?) =
    HarvestBatchEntity(meta.toColumns(syncedVersion), code, date, extractorName, honeyType, notes, containerId, emptiedOn, qualityClass?.code, qualityMark)

fun HarvestBatchEntity.toDomain() = HarvestBatch(
    meta.toDomain(), code, date, extractorName, honeyType, notes, containerId, emptiedOn,
    qualityClass?.let { QualityClass.fromCode(it) }, qualityMark,
)

fun HarvestAnalysis.toEntity(syncedVersion: Int?) = HarvestAnalysisEntity(
    meta.toColumns(syncedVersion), batchId, date, lab, waterMilli, hmfMilli, diastaseMilli, sugarSumMilli, sucroseMilli, insolubleMilli,
    freeAcidsMilli, conductivityMilli, notes,
)

fun HarvestAnalysisEntity.toDomain() = HarvestAnalysis(
    meta.toDomain(), batchId, date, lab, waterMilli, hmfMilli, diastaseMilli, sugarSumMilli, sucroseMilli, insolubleMilli, freeAcidsMilli,
    conductivityMilli, notes,
)

fun HarvestContainer.toEntity(syncedVersion: Int?) = HarvestContainerEntity(meta.toColumns(syncedVersion), name, typeId)

fun HarvestContainerEntity.toDomain() = HarvestContainer(meta.toDomain(), name, typeId)

fun ContainerType.toEntity(syncedVersion: Int?) =
    ContainerTypeEntity(meta.toColumns(syncedVersion), name, prefix, labelSize?.widthMm, labelSize?.heightMm)

fun ContainerTypeEntity.toDomain() = ContainerType(meta.toDomain(), name, prefix, labelSize(labelWidthMm, labelHeightMm))

fun HarvestEntry.toEntity(syncedVersion: Int?) =
    HarvestEntryEntity(meta.toColumns(syncedVersion), batchId, colonyId, amount.value)

fun HarvestEntryEntity.toDomain() = HarvestEntry(meta.toDomain(), batchId, colonyId, Grams(amountGrams))

fun Task.toEntity(syncedVersion: Int?) =
    TaskEntity(meta.toColumns(syncedVersion), colonyId, dueDate, title, notes, doneAt, apiaryId, personId, containerId)

fun TaskEntity.toDomain() = Task(meta.toDomain(), colonyId, dueDate, title, notes, doneAt, apiaryId, personId, containerId)

fun Person.toEntity(syncedVersion: Int?) = PersonEntity(meta.toColumns(syncedVersion), name, active)

fun PersonEntity.toDomain() = Person(meta.toDomain(), name, active)

fun HiveStay.toEntity(syncedVersion: Int?) = HiveStayEntity(meta.toColumns(syncedVersion), hiveId, apiaryId, from, to)

fun HiveStayEntity.toDomain() = HiveStay(meta.toDomain(), hiveId, apiaryId, fromDate, toDate)

fun HarvestFilling.toEntity(syncedVersion: Int?) =
    HarvestFillingEntity(meta.toColumns(syncedVersion), batchId, date, jars, labelFrom, labelTo, jarGrams, notes)

fun HarvestFillingEntity.toDomain() = HarvestFilling(meta.toDomain(), batchId, date, jars, labelFrom, labelTo, jarGrams, notes)

fun HarvestLiquefaction.toEntity(syncedVersion: Int?) =
    HarvestLiquefactionEntity(meta.toColumns(syncedVersion), batchId, date, honeyCelsius, device, deviceCelsius, notes)

fun HarvestLiquefactionEntity.toDomain() = HarvestLiquefaction(meta.toDomain(), batchId, date, honeyCelsius, device, deviceCelsius, notes)

fun HarvestCleaning.toEntity(syncedVersion: Int?) =
    HarvestCleaningEntity(meta.toColumns(syncedVersion), date, CleaningItem.join(cleaned), CleaningCheck.join(checked), agent, personId, notes)

fun HarvestCleaningEntity.toDomain() = HarvestCleaning(meta.toDomain(), date, CleaningItem.parse(cleaned), CleaningCheck.parse(checked), agent, personId, notes)
