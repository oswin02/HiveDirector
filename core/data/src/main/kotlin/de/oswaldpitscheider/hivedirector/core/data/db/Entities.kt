package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// One table per synced record type. No foreign keys (ADR 0017); reference columns are indexed.
// Enums are stored by their stable code, weights in grams, scales as numbers.

/** Since version 13 with its [contactId] (AC-05). */
@Entity(tableName = "apiary", primaryKeys = ["id"], indices = [Index("contactId")])
data class ApiaryEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val locationText: String?,
    val latitude: Double?,
    val longitude: Double?,
    val notes: String?,
    val contactId: UUID? = null,
)

/** Since version 13 (AC-01): the owner of the land under apiaries. */
@Entity(tableName = "contact", primaryKeys = ["id"])
data class ContactEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val phone: String,
    val notes: String?,
)

/** AC-02: a contact with the number of its live apiaries. */
data class ContactWithApiaryCount(
    @Embedded val contact: ContactEntity,
    val apiaryCount: Int,
)

/** Up to version 3 with an `apiaryId`; since version 4 the apiary is in [HiveStayEntity] (WA-11). */
@Entity(tableName = "hive", primaryKeys = ["id"], indices = [Index("ownTypeId")])
data class HiveEntity(
    @Embedded val meta: MetaColumns,
    val number: String,
    val name: String?,
    val status: String,
    val notes: String?,
    /** Since version 5 (HT-01): the code of a predefined type. */
    val type: String? = null,
    /** Since version 5 (HT-01). */
    val ownTypeId: UUID? = null,
)

/** A hive read for the screens, with the apiary of its open stay (WA-11). */
data class HiveWithApiary(
    @Embedded val hive: HiveEntity,
    val currentApiaryId: UUID?,
)

/** Since version 4 (WA-11). */
@Entity(tableName = "hive_stay", primaryKeys = ["id"], indices = [Index("hiveId"), Index("apiaryId")])
data class HiveStayEntity(
    @Embedded val meta: MetaColumns,
    val hiveId: UUID,
    val apiaryId: UUID,
    val fromDate: LocalDate,
    val toDate: LocalDate?,
)

@Entity(tableName = "colony", primaryKeys = ["id"])
data class ColonyEntity(
    @Embedded val meta: MetaColumns,
    /** Optional since version 2 (LO-08). */
    val name: String?,
    val origin: String?,
    val originNotes: String?,
    val status: String,
    val inspectionIntervalDays: Int?,
    val notes: String?,
    /** Since version 16 (BT-12). */
    val breedingExclusion: String?,
    /** Since version 24 (RM-42). */
    val inspectionSkippedOn: LocalDate?,
)

/** Since version 15 (QN-01): a queen with her pedigree; replaces the queen columns of the colony. */
@Entity(tableName = "queen", primaryKeys = ["id"], indices = [Index("motherId"), Index("fatherQueenId"), Index("rearingSeriesId")])
data class QueenEntity(
    @Embedded val meta: MetaColumns,
    val studbookNumber: String?,
    val year: Int?,
    val marked: Boolean?,
    val clipped: Boolean?,
    val breed: String?,
    val line: String?,
    val origin: String?,
    val status: String,
    val statusDate: LocalDate?,
    val motherId: UUID?,
    val motherText: String?,
    val father: String?,
    val fatherQueenId: UUID?,
    val fatherText: String?,
    val mating: String?,
    val matingPlace: String?,
    val matingDate: LocalDate?,
    val notes: String?,
    /** Since version 28 (RS-17). */
    val rearingSeriesId: UUID? = null,
)

/** Since version 15 (QN-10): a queen heading a colony. */
@Entity(tableName = "queen_assignment", primaryKeys = ["id"], indices = [Index("colonyId"), Index("queenId")])
data class QueenAssignmentEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val queenId: UUID,
    val fromDate: LocalDate,
    val toDate: LocalDate?,
)

/** Since version 16 (BT-09): a needle test of a colony. */
@Entity(tableName = "needle_test", primaryKeys = ["id"], indices = [Index("colonyId")])
data class NeedleTestEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val date: LocalDate,
    val cellsTested: Int,
    val cellsCleared: Int,
)

/** Since version 16 (BT-10): a powdered sugar test of a colony. */
@Entity(tableName = "sugar_test", primaryKeys = ["id"], indices = [Index("colonyId")])
data class SugarTestEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val date: LocalDate,
    val grossWeightTenths: Int,
    val emptyWeightTenths: Int,
    val mites: Int,
)

/** Since version 23 (CB-02): combs and boxes given (+) and taken (−) at a colony; 0 is stored as null. */
@Entity(tableName = "comb_change", primaryKeys = ["id"], indices = [Index("colonyId"), Index("hiveId"), Index("personId")])
data class CombChangeEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val hiveId: UUID?,
    val date: LocalDate,
    val combsChange: Int?,
    val foundationChange: Int?,
    val broodCombsChange: Int?,
    val foodCombsChange: Int?,
    val droneFramesChange: Int?,
    val honeySupersChange: Int?,
    val droneBroodCut: Boolean,
    val personId: UUID?,
    val notes: String?,
)

/** Since version 26 (FD-04): feed given to a colony; [amountMilli] is in thousandths of the unit. */
@Entity(tableName = "feeding", primaryKeys = ["id"], indices = [Index("colonyId"), Index("hiveId"), Index("personId")])
data class FeedingEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val hiveId: UUID?,
    val date: LocalDate,
    val feed: String,
    val unit: String,
    val product: String?,
    val amountMilli: Int?,
    val personId: UUID?,
    val notes: String?,
)

/** Since version 27 (CA-01): an event of the operation; [startTime] is "HH:mm". */
@Entity(tableName = "calendar_event", primaryKeys = ["id"], indices = [Index("colonyId"), Index("apiaryId"), Index("startDate")])
data class CalendarEventEntity(
    @Embedded val meta: MetaColumns,
    val title: String,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val startTime: String?,
    val apiaryId: UUID?,
    val colonyId: UUID?,
    val notes: String?,
)

/**
 * Since version 28 (RS-23): a mating station. [openings] is text like `6@07:00-09:00;3@18:00-19:30` (ISO weekday),
 * [openingDates] like `2027-06-03@17:00-18:30`; both empty for none.
 */
@Entity(tableName = "mating_station", primaryKeys = ["id"])
data class MatingStationEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val number: String?,
    val droneColony: String?,
    val droneLine: String?,
    val seasonStart: LocalDate?,
    val seasonEnd: LocalDate?,
    val openings: String,
    val openingDates: String,
    val meetingPoint: String?,
    val feeCents: Int?,
    val wardenName: String?,
    val wardenPhone: String?,
    val notes: String?,
)

/** Since version 28 (RS-01): a rearing series. [steps] is text like `DRONES:-25:0;FINISHER_PREPARE:-9:1` (code, day, on). */
@Entity(
    tableName = "rearing_series",
    primaryKeys = ["id"],
    indices = [Index("breederQueenId"), Index("starterColonyId"), Index("finisherColonyId"), Index("matingStationId"), Index("graftDate")],
)
data class RearingSeriesEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val graftDate: LocalDate,
    val breederQueenId: UUID?,
    val breederText: String?,
    val starterColonyId: UUID?,
    val finisherColonyId: UUID?,
    val grafted: Int?,
    val accepted: Int?,
    val capped: Int?,
    val hatched: Int?,
    val laying: Int?,
    val steps: String,
    val matingStationId: UUID?,
    val matingStationName: String?,
    val droneColony: String?,
    val cancelledDate: LocalDate?,
    val notes: String?,
)

/** Since version 28 (RS-14): a mating nuc of a series. */
@Entity(tableName = "rearing_cell", primaryKeys = ["id"], indices = [Index("seriesId"), Index("hiveId"), Index("queenId")])
data class RearingCellEntity(
    @Embedded val meta: MetaColumns,
    val seriesId: UUID,
    val hiveId: UUID?,
    val label: String?,
    val givenDate: LocalDate?,
    val outcome: String,
    val queenId: UUID?,
)

/** Since version 21 (CF-09): how a colony was formed. */
@Entity(tableName = "colony_formation", primaryKeys = ["id"], indices = [Index("colonyId"), Index("rearingSeriesId")])
data class ColonyFormationEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val kind: String,
    val date: LocalDate,
    val motherColonyId: UUID?,
    val broodFrames: Int?,
    val foodFrames: Int?,
    val queenGiven: String,
    val queenId: UUID?,
    val source: String?,
    val notes: String?,
    /** Since version 28 (RS-32). */
    val rearingSeriesId: UUID? = null,
)

/** Since version 19 (KO-01): a Körung result of a queen. [counts] is text like `HAIR_SHORT=35;HAIR_MEDIUM=15`. */
@Entity(tableName = "koerung_result", primaryKeys = ["id"], indices = [Index("queenId")])
data class KoerungResultEntity(
    @Embedded val meta: MetaColumns,
    val queenId: UUID,
    val date: LocalDate,
    val kind: String,
    val workers: Int?,
    val drones: Int?,
    val cubitalIndexHundredths: Int?,
    val hantelIndexHundredths: Int?,
    val discoidalShiftHundredths: Int?,
    val counts: String,
)

/** Since version 18 (BT-06): the yearly breeding assessment of a colony. */
@Entity(tableName = "breeding_assessment", primaryKeys = ["id"], indices = [Index("colonyId")])
data class BreedingAssessmentEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val year: Int,
    val springDevelopment: Int?,
    val earlyFlowStrength: Int?,
    val winteringIn: Int?,
    val winteringOut: Int?,
)

@Entity(tableName = "colony_placement", primaryKeys = ["id"], indices = [Index("colonyId"), Index("hiveId")])
data class ColonyPlacementEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val hiveId: UUID,
    val fromDate: LocalDate,
    val toDate: LocalDate?,
)

@Entity(tableName = "inspection", primaryKeys = ["id"], indices = [Index("colonyId"), Index("hiveId"), Index("personId")])
data class InspectionEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val hiveId: UUID?,
    val date: LocalDate,
    val strength: Int?,
    val broodFrames: Int?,
    val eggsSeen: Boolean?,
    val openBroodSeen: Boolean?,
    val cappedBroodSeen: Boolean?,
    val queenSeen: Boolean?,
    val queenCells: String?,
    val queenlessSuspected: Boolean?,
    val foodStores: Int?,
    val notes: String?,
    /** Since version 3 (WA-02). */
    val personId: UUID?,
    /** Since version 17 (BT-01): half points, 2 to 8. */
    val gentleness: Int?,
    val calmness: Int?,
    val swarmTendency: Int?,
)

@Entity(tableName = "treatment", primaryKeys = ["id"], indices = [Index("colonyId"), Index("personId"), Index("purchaseId")])
data class TreatmentEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val date: LocalDate,
    val endDate: LocalDate?,
    val product: String,
    val dose: String?,
    val withdrawalDays: Int,
    val notes: String?,
    /** Since version 3 (WA-02). */
    val personId: UUID?,
    /** Since version 10 (TR-03). */
    val purchaseId: UUID? = null,
)

/** Since version 10 (AT-01): a photo or a receipt; the content is a file next to the sync file. */
@Entity(tableName = "attachment", primaryKeys = ["id"], indices = [Index("inspectionId"), Index("purchaseId"), Index("analysisId"), Index("bookingId"), Index("koerungId")])
data class AttachmentEntity(
    @Embedded val meta: MetaColumns,
    val inspectionId: UUID?,
    val purchaseId: UUID?,
    /** The code of the kind. */
    val kind: String,
    val hash: String,
    val mimeType: String,
    val sizeBytes: Int,
    val fileName: String?,
    val position: Int,
    /** Since version 12 (HQ-06): the honey analysis a lab report belongs to. */
    val analysisId: UUID? = null,
    /** Since version 14 (MO-05): the booking a receipt belongs to; such a row belongs to the business file. */
    val bookingId: UUID? = null,
    /** Since version 20 (KO-05): the Körung result a Körung report belongs to. */
    val koerungId: UUID? = null,
)

/** Since version 10 (TR-01): a purchase of a medicine. */
@Entity(tableName = "medicine_purchase", primaryKeys = ["id"])
data class MedicinePurchaseEntity(
    @Embedded val meta: MetaColumns,
    val product: String,
    val activeIngredient: String?,
    val batchNumber: String?,
    val purchasedOn: LocalDate,
    val supplier: String?,
    val quantity: String?,
    val notes: String?,
)

/** Since version 11 (VL-01): a vehicle of the operation. */
@Entity(tableName = "vehicle", primaryKeys = ["id"])
data class VehicleEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val plate: String?,
    val active: Boolean,
)

/** Since version 11 (TT-01): the working time of a person. */
@Entity(tableName = "time_entry", primaryKeys = ["id"], indices = [Index("personId"), Index("date")])
data class TimeEntryEntity(
    @Embedded val meta: MetaColumns,
    val personId: UUID,
    val date: LocalDate,
    val durationMinutes: Int,
    /** The code of the activity. */
    val activity: String,
    val apiaryId: UUID?,
    val colonyId: UUID?,
    val notes: String?,
    /** Since version 25 (TT-06). */
    val createdBy: UUID?,
)

/** Since version 11 (VL-02): a trip with a vehicle. */
@Entity(tableName = "trip", primaryKeys = ["id"], indices = [Index("personId"), Index("vehicleId"), Index("date")])
data class TripEntity(
    @Embedded val meta: MetaColumns,
    val personId: UUID,
    val vehicleId: UUID,
    val date: LocalDate,
    val distanceKm: Int,
    val startKm: Int?,
    val endKm: Int?,
    val fromApiaryId: UUID?,
    val fromText: String?,
    val toApiaryId: UUID?,
    val toText: String?,
    val purpose: String?,
    /** Since version 25 (VL-07). */
    val createdBy: UUID?,
)

@Entity(tableName = "harvest_batch", primaryKeys = ["id"], indices = [Index("containerId")])
data class HarvestBatchEntity(
    @Embedded val meta: MetaColumns,
    val code: String,
    val date: LocalDate,
    val extractorName: String?,
    val honeyType: String?,
    val notes: String?,
    /** Since version 7 (HV-26). */
    val containerId: UUID? = null,
    /** Since version 7 (HV-27). */
    val emptiedOn: LocalDate? = null,
    /** Since version 12 (HQ-01): the code of the quality class. */
    val qualityClass: String? = null,
    @ColumnInfo(defaultValue = "0") val qualityMark: Boolean = false,
)

/** Since version 7 (HV-26): a container of honey. */
@Entity(tableName = "harvest_container", primaryKeys = ["id"], indices = [Index("typeId")])
data class HarvestContainerEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    /** Since version 8 (HV-29). */
    val typeId: UUID? = null,
)

/** Since version 8 (HV-28): a kind of container with its prefix and label size. */
@Entity(tableName = "container_type", primaryKeys = ["id"])
data class ContainerTypeEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val prefix: String,
    val labelWidthMm: Int? = null,
    val labelHeightMm: Int? = null,
)

@Entity(tableName = "harvest_entry", primaryKeys = ["id"], indices = [Index("batchId"), Index("colonyId")])
data class HarvestEntryEntity(
    @Embedded val meta: MetaColumns,
    val batchId: UUID,
    val colonyId: UUID?,
    val amountGrams: Int,
)

/** The table `reminder` until version 2 (WA-03). */
@Entity(
    tableName = "task",
    primaryKeys = ["id"],
    indices = [Index("colonyId"), Index("apiaryId"), Index("personId"), Index("containerId"), Index("rearingSeriesId")],
)
data class TaskEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID?,
    val dueDate: LocalDate,
    val title: String,
    val notes: String?,
    val doneAt: Instant?,
    val apiaryId: UUID?,
    val personId: UUID?,
    /** Since version 9 (HV-30). */
    val containerId: UUID?,
    /** Since version 28 (RS-06). */
    val rearingSeriesId: UUID? = null,
    /** Since version 28 (RS-06): the code of the step. */
    val rearingStep: String? = null,
)

/** Since version 5 (HT-04). */
@Entity(tableName = "own_hive_type", primaryKeys = ["id"])
data class OwnHiveTypeEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    /** HT-10: the code of the label colour. */
    val colour: String,
    /** Since version 7 (HT-12). */
    @ColumnInfo(defaultValue = "1") val removalAllowed: Boolean = true,
    /** Since version 7 (HV-20): grams of a full honey comb. */
    val combWeightGrams: Int? = null,
    /** Since version 8 (HT-14); filled from the name by the migration. */
    @ColumnInfo(defaultValue = "") val prefix: String = "",
    /** Since version 8 (HT-13). */
    val labelWidthMm: Int? = null,
    val labelHeightMm: Int? = null,
)

/** Since version 7 (HV-22): one run of extracting combs, a part of a batch. */
@Entity(tableName = "harvest_extraction", primaryKeys = ["id"], indices = [Index("batchId"), Index("personId")])
data class HarvestExtractionEntity(
    @Embedded val meta: MetaColumns,
    val batchId: UUID,
    val date: LocalDate,
    val personId: UUID?,
    val amountGrams: Int,
    /** Since version 12 (HQ-17). */
    val waterMilli: Int? = null,
)

/** Since version 7 (HV-12): honey taken from a colony before the extraction. */
@Entity(tableName = "harvest_removal", primaryKeys = ["id"], indices = [Index("colonyId"), Index("personId"), Index("extractionId")])
data class HarvestRemovalEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val date: LocalDate,
    val combs: Int? = null,
    val amountGrams: Int? = null,
    val amountEntered: Boolean = false,
    val honeyType: String? = null,
    val personId: UUID? = null,
    val extractionId: UUID? = null,
)

/** Since version 7 (HT-11): the changes of a predefined hive type; a null column keeps the default of the type. */
@Entity(tableName = "hive_type_setting", primaryKeys = ["id"])
data class HiveTypeSettingEntity(
    @Embedded val meta: MetaColumns,
    val code: String,
    val name: String? = null,
    val colour: String? = null,
    val removalAllowed: Boolean? = null,
    val combWeightGrams: Int? = null,
    /** Since version 8 (HT-13, HT-14). */
    val prefix: String? = null,
    val labelWidthMm: Int? = null,
    val labelHeightMm: Int? = null,
)

/** Since version 6 (TP-01): one row for every kind; the columns of another kind are null. */
@Entity(tableName = "template", primaryKeys = ["id"], indices = [Index("personId")])
data class TemplateEntity(
    @Embedded val meta: MetaColumns,
    val kind: String,
    val name: String,
    val position: Int,
    val quickAction: Boolean,
    val product: String?,
    val dose: String?,
    val lengthDays: Int?,
    val withdrawalDays: Int?,
    val title: String?,
    val dueInDays: Int?,
    val personId: UUID?,
    val strength: Int?,
    val broodFrames: Int?,
    val eggsSeen: Boolean?,
    val openBroodSeen: Boolean?,
    val cappedBroodSeen: Boolean?,
    val queenSeen: Boolean?,
    val queenCells: String?,
    val queenlessSuspected: Boolean?,
    val foodStores: Int?,
    val notes: String?,
    /** Since version 17 (BT-03): half points, 2 to 8. */
    val gentleness: Int?,
    val calmness: Int?,
    val swarmTendency: Int?,
    /** Since version 26 (FD-12): the feeding fields; `product` is shared with the treatment. */
    val feed: String?,
    val unit: String?,
    val amountMilli: Int?,
)

/** Since version 3 (WA-01). */
@Entity(tableName = "person", primaryKeys = ["id"])
data class PersonEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val active: Boolean,
)

/** Since version 12 (HQ-03): a lab analysis of a batch; the values are in thousandths of their units. */
@Entity(tableName = "harvest_analysis", primaryKeys = ["id"], indices = [Index("batchId")])
data class HarvestAnalysisEntity(
    @Embedded val meta: MetaColumns,
    val batchId: UUID,
    val date: LocalDate,
    val lab: String?,
    val waterMilli: Int?,
    val hmfMilli: Int?,
    val diastaseMilli: Int?,
    val sugarSumMilli: Int?,
    val sucroseMilli: Int?,
    val insolubleMilli: Int?,
    val freeAcidsMilli: Int?,
    val conductivityMilli: Int?,
    val notes: String?,
)

/** Since version 12 (HQ-07): honey of a batch filled into jars. */
@Entity(tableName = "harvest_filling", primaryKeys = ["id"], indices = [Index("batchId"), Index("jarItemId"), Index("lidItemId"), Index("labelItemId")])
data class HarvestFillingEntity(
    @Embedded val meta: MetaColumns,
    val batchId: UUID,
    val date: LocalDate,
    val jars: Int,
    val labelFrom: Int?,
    val labelTo: Int?,
    val jarGrams: Int?,
    val notes: String?,
    /** Since version 14 (ST-06): the stock items the filling used. */
    val jarItemId: UUID? = null,
    val lidItemId: UUID? = null,
    val labelItemId: UUID? = null,
)

/** Since version 12 (HQ-09): honey of a batch that was warmed to make it liquid again. */
@Entity(tableName = "harvest_liquefaction", primaryKeys = ["id"], indices = [Index("batchId")])
data class HarvestLiquefactionEntity(
    @Embedded val meta: MetaColumns,
    val batchId: UUID,
    val date: LocalDate,
    val honeyCelsius: Int,
    val device: String?,
    val deviceCelsius: Int?,
    val notes: String?,
)

/** Since version 12 (HQ-13): a cleaning of the extraction room; [cleaned] and [checked] are texts of codes. */
@Entity(tableName = "harvest_cleaning", primaryKeys = ["id"], indices = [Index("date")])
data class HarvestCleaningEntity(
    @Embedded val meta: MetaColumns,
    val date: LocalDate,
    val cleaned: String,
    val checked: String,
    val agent: String?,
    val personId: UUID?,
    val notes: String?,
)

/** Since version 14 (ST-01): material of the operation, in the beekeeping file. */
@Entity(tableName = "stock_item", primaryKeys = ["id"])
data class StockItemEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val kind: String,
    val unit: String,
    val minimumMilli: Int?,
    val place: String?,
    val active: Boolean,
    val notes: String?,
)

/** Since version 14 (ST-05): a change of an item's stock. */
@Entity(tableName = "stock_booking", primaryKeys = ["id"], indices = [Index("itemId")])
data class StockBookingEntity(
    @Embedded val meta: MetaColumns,
    val itemId: UUID,
    val date: LocalDate,
    val quantityMilli: Int,
    val reason: String,
    val notes: String?,
)

/** Since version 14 (MO-01): an income or expense, in the business file. */
@Entity(tableName = "booking", primaryKeys = ["id"], indices = [Index("subcategoryId")])
data class BookingEntity(
    @Embedded val meta: MetaColumns,
    val type: String,
    val date: LocalDate,
    val category: String,
    val subcategoryId: UUID?,
    val amountCents: Int,
    val vatPermille: Int?,
    val description: String?,
    val stockBookingId: UUID?,
    val notes: String?,
)

/** Since version 14 (MO-03): an own subcategory. */
@Entity(tableName = "booking_subcategory", primaryKeys = ["id"])
data class BookingSubcategoryEntity(
    @Embedded val meta: MetaColumns,
    val category: String,
    val name: String,
)

/** Since version 14 (SA-01). */
@Entity(tableName = "product", primaryKeys = ["id"])
data class ProductEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val honeyType: String?,
    val jarGrams: Int?,
    val consumerPriceCents: Int,
    val retailerPriceCents: Int?,
    val active: Boolean,
)

/** Since version 14 (SA-02). */
@Entity(tableName = "customer", primaryKeys = ["id"])
data class CustomerEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val retailer: Boolean,
    val phone: String?,
    val address: String?,
    val notes: String?,
    val active: Boolean,
)

/** Since version 14 (SA-03). */
@Entity(tableName = "sale", primaryKeys = ["id"], indices = [Index("customerId")])
data class SaleEntity(
    @Embedded val meta: MetaColumns,
    val date: LocalDate,
    val customerId: UUID?,
    val notes: String?,
)

/** Since version 14 (SA-03). */
@Entity(tableName = "sale_line", primaryKeys = ["id"], indices = [Index("saleId"), Index("productId"), Index("batchId")])
data class SaleLineEntity(
    @Embedded val meta: MetaColumns,
    val saleId: UUID,
    val productId: UUID,
    val batchId: UUID,
    val jarGrams: Int?,
    val jars: Int?,
    val grams: Int?,
    val unitPriceCents: Int,
    val vatPermille: Int?,
)

/** Since version 14 (SA-10). */
@Entity(tableName = "honey_correction", primaryKeys = ["id"], indices = [Index("batchId")])
data class HoneyCorrectionEntity(
    @Embedded val meta: MetaColumns,
    val batchId: UUID,
    val date: LocalDate,
    val jarGrams: Int?,
    val jars: Int?,
    val grams: Int?,
    val reason: String,
    val notes: String?,
)
