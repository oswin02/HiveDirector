package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// One table per synced record type. No foreign keys (ADR 0017); reference columns are indexed.
// Enums are stored by their stable code, weights in grams, scales as numbers.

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
