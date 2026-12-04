package de.oswaldpitscheider.hivedirector.core.data.db

import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.orNullIfZero
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit

import java.time.LocalTime
import java.time.DayOfWeek
import java.time.LocalDate
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.OpeningDate
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.WeeklyOpening
import java.util.UUID
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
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

fun Colony.toEntity(syncedVersion: Int?) = ColonyEntity(
    meta.toColumns(syncedVersion), name, origin?.code, originNotes,
    status.code, inspectionIntervalDays, notes, breedingExclusion?.code, inspectionSkippedOn,
)

fun ColonyEntity.toDomain() = Colony(
    meta.toDomain(), name, origin?.let { decode(it, "colony origin", ColonyOrigin::fromCode) }, originNotes,
    decode(status, "colony status", ColonyStatus::fromCode),
    inspectionIntervalDays, notes, breedingExclusion?.let { decode(it, "breeding exclusion", BreedingExclusion::fromCode) },
    inspectionSkippedOn,
)

fun Queen.toEntity(syncedVersion: Int?) = QueenEntity(
    meta.toColumns(syncedVersion), studbookNumber, year, marked, clipped, breed?.code, line, origin?.code, status.code, statusDate,
    motherId, motherText, father?.code, fatherQueenId, fatherText, mating?.code, matingPlace, matingDate, notes, rearingSeriesId,
)

fun QueenEntity.toDomain() = Queen(
    meta.toDomain(), studbookNumber, year, marked, clipped, breed?.let { decode(it, "queen breed", QueenBreed::fromCode) }, line,
    origin?.let { decode(it, "queen origin", QueenOrigin::fromCode) }, decode(status, "queen status", QueenStatus::fromCode), statusDate,
    motherId, motherText, father?.let { decode(it, "queen father", QueenFather::fromCode) }, fatherQueenId, fatherText,
    mating?.let { decode(it, "queen mating", QueenMating::fromCode) }, matingPlace, matingDate, notes, rearingSeriesId,
)

fun QueenAssignment.toEntity(syncedVersion: Int?) = QueenAssignmentEntity(meta.toColumns(syncedVersion), colonyId, queenId, from, to)

fun QueenAssignmentEntity.toDomain() = QueenAssignment(meta.toDomain(), colonyId, queenId, fromDate, toDate)

fun NeedleTest.toEntity(syncedVersion: Int?) = NeedleTestEntity(meta.toColumns(syncedVersion), colonyId, date, cellsTested, cellsCleared)

fun NeedleTestEntity.toDomain() = NeedleTest(meta.toDomain(), colonyId, date, cellsTested, cellsCleared)

fun SugarTest.toEntity(syncedVersion: Int?) = SugarTestEntity(meta.toColumns(syncedVersion), colonyId, date, grossWeightTenths, emptyWeightTenths, mites)

fun SugarTestEntity.toDomain() = SugarTest(meta.toDomain(), colonyId, date, grossWeightTenths, emptyWeightTenths, mites)

fun BreedingAssessment.toEntity(syncedVersion: Int?) = BreedingAssessmentEntity(
    meta.toColumns(syncedVersion), colonyId, year, springDevelopment?.halves, earlyFlowStrength?.halves, winteringIn, winteringOut,
)

fun BreedingAssessmentEntity.toDomain() = BreedingAssessment(
    meta.toDomain(), colonyId, year, springDevelopment?.let(::TraitScore), earlyFlowStrength?.let(::TraitScore), winteringIn, winteringOut,
)

fun KoerungResult.toEntity(syncedVersion: Int?) = KoerungResultEntity(
    meta.toColumns(syncedVersion), queenId, date, kind.code, workers, drones, cubitalIndexHundredths, hantelIndexHundredths,
    discoidalShiftHundredths, counts.entries.sortedBy { it.key.code }.joinToString(";") { "${it.key.code}=${it.value}" },
)

fun KoerungResultEntity.toDomain() = KoerungResult(
    meta.toDomain(), queenId, date, requireNotNull(KoerungKind.fromCode(kind)) { "Unknown Körung kind $kind" }, workers, drones,
    cubitalIndexHundredths, hantelIndexHundredths, discoidalShiftHundredths,
    counts.split(';').filter { it.isNotEmpty() }.mapNotNull { part ->
        val (code, value) = part.split('=', limit = 2).let { it[0] to it.getOrNull(1)?.toIntOrNull() }
        KoerungCount.fromCode(code)?.let { count -> value?.let { count to it } }
    }.toMap(),
)

fun CombChange.toEntity(syncedVersion: Int?) = CombChangeEntity(
    meta.toColumns(syncedVersion), colonyId, hiveId, date,
    changes.combs.orNullIfZero(), changes.foundation.orNullIfZero(), changes.broodCombs.orNullIfZero(), changes.foodCombs.orNullIfZero(),
    changes.droneFrames.orNullIfZero(), changes.honeySupers.orNullIfZero(), droneBroodCut, personId, notes,
)

fun CombChangeEntity.toDomain() = CombChange(
    meta.toDomain(), colonyId, hiveId, date,
    CombChanges.of(combsChange, foundationChange, broodCombsChange, foodCombsChange, droneFramesChange, honeySupersChange), droneBroodCut, personId, notes,
)

fun ColonyFormation.toEntity(syncedVersion: Int?) = ColonyFormationEntity(
    meta.toColumns(syncedVersion), colonyId, kind.code, date, motherColonyId, broodFrames, foodFrames, queenGiven.code, queenId, source, notes,
    rearingSeriesId,
)

fun ColonyFormationEntity.toDomain() = ColonyFormation(
    meta.toDomain(), colonyId, requireNotNull(FormationKind.fromCode(kind)) { "Unknown formation kind $kind" }, date, motherColonyId, broodFrames, foodFrames,
    requireNotNull(QueenGiven.fromCode(queenGiven)) { "Unknown queen choice $queenGiven" }, queenId, source, notes, rearingSeriesId,
)

fun ColonyPlacement.toEntity(syncedVersion: Int?) =
    ColonyPlacementEntity(meta.toColumns(syncedVersion), colonyId, hiveId, from, to)

fun ColonyPlacementEntity.toDomain() = ColonyPlacement(meta.toDomain(), colonyId, hiveId, fromDate, toDate)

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

fun Vehicle.toEntity(syncedVersion: Int?) = VehicleEntity(meta.toColumns(syncedVersion), name, plate, active)

fun VehicleEntity.toDomain() = Vehicle(meta.toDomain(), name, plate, active)

fun TimeEntry.toEntity(syncedVersion: Int?) =
    TimeEntryEntity(meta.toColumns(syncedVersion), personId, date, durationMinutes, activity.code, apiaryId, colonyId, notes, createdBy)

fun TimeEntryEntity.toDomain() =
    TimeEntry(meta.toDomain(), personId, date, durationMinutes, checkNotNull(ActivityType.fromCode(activity)), apiaryId, colonyId, notes, createdBy)

fun Trip.toEntity(syncedVersion: Int?) =
    TripEntity(meta.toColumns(syncedVersion), personId, vehicleId, date, distanceKm, startKm, endKm, fromApiaryId, fromText, toApiaryId, toText, purpose, createdBy)

fun TripEntity.toDomain() =
    Trip(meta.toDomain(), personId, vehicleId, date, distanceKm, startKm, endKm, fromApiaryId, fromText, toApiaryId, toText, purpose, createdBy)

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
    TaskEntity(meta.toColumns(syncedVersion), colonyId, dueDate, title, notes, doneAt, apiaryId, personId, containerId, rearingSeriesId, rearingStep?.code)

fun TaskEntity.toDomain() = Task(
    meta.toDomain(), colonyId, dueDate, title, notes, doneAt, apiaryId, personId, containerId, rearingSeriesId,
    rearingStep?.let { decode(it, "rearing step", RearingStep::fromCode) },
)

// RS-01, RS-14, RS-23: queen rearing (database version 28).

fun MatingStation.toEntity(syncedVersion: Int?) = MatingStationEntity(
    meta.toColumns(syncedVersion), name, number, droneColony, droneLine, seasonStart, seasonEnd,
    openings.joinToString(";") { "${it.weekday.value}@${it.from}-${it.to}" },
    openingDates.joinToString(";") { "${it.date}@${it.from}-${it.to}" },
    meetingPoint, feeCents, wardenName, wardenPhone, notes,
)

fun MatingStationEntity.toDomain() = MatingStation(
    meta.toDomain(), name, number, droneColony, droneLine, seasonStart, seasonEnd,
    parts(openings).map(::timed).map { (weekday, from, to) -> WeeklyOpening(DayOfWeek.of(weekday.toInt()), from, to) },
    parts(openingDates).map(::timed).map { (date, from, to) -> OpeningDate(LocalDate.parse(date), from, to) },
    meetingPoint, feeCents, wardenName, wardenPhone, notes,
)

fun RearingSeries.toEntity(syncedVersion: Int?) = RearingSeriesEntity(
    meta.toColumns(syncedVersion), name, graftDate, breederQueenId, breederText, starterColonyId, finisherColonyId,
    grafted, accepted, capped, hatched, laying, steps.joinToString(";") { "${it.step.code}:${it.day}:${if (it.on) 1 else 0}" },
    matingStationId, matingStationName, droneColony, cancelledDate, notes,
)

fun RearingSeriesEntity.toDomain() = RearingSeries(
    meta.toDomain(), name, graftDate, breederQueenId, breederText, starterColonyId, finisherColonyId, grafted, accepted, capped, hatched, laying,
    parts(steps).map { part ->
        val (code, day, on) = part.split(':')
        RearingStepPlan(decode(code, "rearing step", RearingStep::fromCode), day.toInt(), on == "1")
    },
    matingStationId, matingStationName, droneColony, cancelledDate, notes,
)

fun RearingCell.toEntity(syncedVersion: Int?) =
    RearingCellEntity(meta.toColumns(syncedVersion), seriesId, hiveId, label, givenDate, outcome.code, queenId)

fun RearingCellEntity.toDomain() =
    RearingCell(meta.toDomain(), seriesId, hiveId, label, givenDate, decode(outcome, "rearing outcome", RearingOutcome::fromCode), queenId)

private fun parts(text: String): List<String> = text.split(';').filter { it.isNotEmpty() }

/** `head@HH:mm-HH:mm` as the head and the two times. */
private fun timed(part: String): Triple<String, LocalTime, LocalTime> {
    val (head, times) = part.split('@', limit = 2)
    val (from, to) = times.split('-', limit = 2)
    return Triple(head, LocalTime.parse(from), LocalTime.parse(to))
}

fun Person.toEntity(syncedVersion: Int?) = PersonEntity(meta.toColumns(syncedVersion), name, active)

fun PersonEntity.toDomain() = Person(meta.toDomain(), name, active)

fun HiveStay.toEntity(syncedVersion: Int?) = HiveStayEntity(meta.toColumns(syncedVersion), hiveId, apiaryId, from, to)

fun HiveStayEntity.toDomain() = HiveStay(meta.toDomain(), hiveId, apiaryId, fromDate, toDate)

fun HarvestFilling.toEntity(syncedVersion: Int?) =
    HarvestFillingEntity(meta.toColumns(syncedVersion), batchId, date, jars, labelFrom, labelTo, jarGrams, notes, jarItemId, lidItemId, labelItemId)

fun HarvestFillingEntity.toDomain() = HarvestFilling(meta.toDomain(), batchId, date, jars, labelFrom, labelTo, jarGrams, notes, jarItemId, lidItemId, labelItemId)

fun HarvestLiquefaction.toEntity(syncedVersion: Int?) =
    HarvestLiquefactionEntity(meta.toColumns(syncedVersion), batchId, date, honeyCelsius, device, deviceCelsius, notes)

fun HarvestLiquefactionEntity.toDomain() = HarvestLiquefaction(meta.toDomain(), batchId, date, honeyCelsius, device, deviceCelsius, notes)

fun HarvestCleaning.toEntity(syncedVersion: Int?) =
    HarvestCleaningEntity(meta.toColumns(syncedVersion), date, CleaningItem.join(cleaned), CleaningCheck.join(checked), agent, personId, notes)

fun HarvestCleaningEntity.toDomain() = HarvestCleaning(meta.toDomain(), date, CleaningItem.parse(cleaned), CleaningCheck.parse(checked), agent, personId, notes)

fun StockItem.toEntity(syncedVersion: Int?) =
    StockItemEntity(meta.toColumns(syncedVersion), name, kind.code, unit.code, minimumMilli, place, active, notes)

fun StockItemEntity.toDomain() = StockItem(
    meta.toDomain(), name, decode(kind, "stock kind", StockKind::fromCode), decode(unit, "stock unit", StockUnit::fromCode), minimumMilli, place, active, notes,
)

fun StockBooking.toEntity(syncedVersion: Int?) = StockBookingEntity(meta.toColumns(syncedVersion), itemId, date, quantityMilli, reason.code, notes)

fun StockBookingEntity.toDomain() = StockBooking(meta.toDomain(), itemId, date, quantityMilli, decode(reason, "stock reason", StockReason::fromCode), notes)

fun Booking.toEntity(syncedVersion: Int?) = BookingEntity(
    meta.toColumns(syncedVersion), type.code, date, category.code, subcategoryId, amountCents, vatPermille, description, stockBookingId, notes,
)

fun BookingEntity.toDomain() = Booking(
    meta.toDomain(), decode(type, "booking type", BookingType::fromCode), date, decode(category, "booking category", BookingCategory::fromCode),
    subcategoryId, amountCents, vatPermille, description, stockBookingId, notes,
)

fun BookingSubcategory.toEntity(syncedVersion: Int?) = BookingSubcategoryEntity(meta.toColumns(syncedVersion), category.code, name)

fun BookingSubcategoryEntity.toDomain() = BookingSubcategory(meta.toDomain(), decode(category, "booking category", BookingCategory::fromCode), name)

fun Product.toEntity(syncedVersion: Int?) =
    ProductEntity(meta.toColumns(syncedVersion), name, honeyType, jarGrams, consumerPriceCents, retailerPriceCents, active)

fun ProductEntity.toDomain() = Product(meta.toDomain(), name, honeyType, jarGrams, consumerPriceCents, retailerPriceCents, active)

fun Customer.toEntity(syncedVersion: Int?) = CustomerEntity(meta.toColumns(syncedVersion), name, retailer, phone, address, notes, active)

fun CustomerEntity.toDomain() = Customer(meta.toDomain(), name, retailer, phone, address, notes, active)

fun Sale.toEntity(syncedVersion: Int?) = SaleEntity(meta.toColumns(syncedVersion), date, customerId, notes)

fun SaleEntity.toDomain() = Sale(meta.toDomain(), date, customerId, notes)

fun SaleLine.toEntity(syncedVersion: Int?) =
    SaleLineEntity(meta.toColumns(syncedVersion), saleId, productId, batchId, jarGrams, jars, grams, unitPriceCents, vatPermille)

fun SaleLineEntity.toDomain() = SaleLine(meta.toDomain(), saleId, productId, batchId, jarGrams, jars, grams, unitPriceCents, vatPermille)

fun HoneyCorrection.toEntity(syncedVersion: Int?) =
    HoneyCorrectionEntity(meta.toColumns(syncedVersion), batchId, date, jarGrams, jars, grams, reason.code, notes)

fun HoneyCorrectionEntity.toDomain() = HoneyCorrection(
    meta.toDomain(), batchId, date, jarGrams, jars, grams, decode(reason, "honey correction reason", HoneyCorrectionReason::fromCode), notes,
)

