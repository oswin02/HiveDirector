package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import java.time.LocalDate
import java.util.UUID

// One table per synced record type. No foreign keys (ADR 0017); reference columns are indexed.
// Enums are stored by their stable code, weights in grams, scales as numbers.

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
