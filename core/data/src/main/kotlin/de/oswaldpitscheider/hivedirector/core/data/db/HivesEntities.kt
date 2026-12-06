package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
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

@Entity(tableName = "colony_placement", primaryKeys = ["id"], indices = [Index("colonyId"), Index("hiveId")])
data class ColonyPlacementEntity(
    @Embedded val meta: MetaColumns,
    val colonyId: UUID,
    val hiveId: UUID,
    val fromDate: LocalDate,
    val toDate: LocalDate?,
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
