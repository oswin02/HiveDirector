package de.oswaldpitscheider.hivedirector.core.data.db

import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.QualityClass

// Domain record ↔ table row. syncedVersion is device-local and exists only in the row.

fun HarvestExtraction.toEntity(syncedVersion: Int?) = HarvestExtractionEntity(meta.toColumns(syncedVersion), batchId, date, personId, amount.value, waterMilli)

fun HarvestExtractionEntity.toDomain() = HarvestExtraction(meta.toDomain(), batchId, date, personId, Grams(amountGrams), waterMilli)

fun HarvestRemoval.toEntity(syncedVersion: Int?) = HarvestRemovalEntity(
    meta.toColumns(syncedVersion), colonyId, date, combs, amount?.value, amountEntered, honeyType, personId, extractionId,
)

fun HarvestRemovalEntity.toDomain() = HarvestRemoval(
    meta.toDomain(), colonyId, date, combs, amountGrams?.let(::Grams), amountEntered, honeyType, personId, extractionId,
)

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

fun HarvestFilling.toEntity(syncedVersion: Int?) =
    HarvestFillingEntity(meta.toColumns(syncedVersion), batchId, date, jars, labelFrom, labelTo, jarGrams, notes, jarItemId, lidItemId, labelItemId)

fun HarvestFillingEntity.toDomain() = HarvestFilling(meta.toDomain(), batchId, date, jars, labelFrom, labelTo, jarGrams, notes, jarItemId, lidItemId, labelItemId)

fun HarvestLiquefaction.toEntity(syncedVersion: Int?) =
    HarvestLiquefactionEntity(meta.toColumns(syncedVersion), batchId, date, honeyCelsius, device, deviceCelsius, notes)

fun HarvestLiquefactionEntity.toDomain() = HarvestLiquefaction(meta.toDomain(), batchId, date, honeyCelsius, device, deviceCelsius, notes)

fun HarvestCleaning.toEntity(syncedVersion: Int?) =
    HarvestCleaningEntity(meta.toColumns(syncedVersion), date, CleaningItem.join(cleaned), CleaningCheck.join(checked), agent, personId, notes)

fun HarvestCleaningEntity.toDomain() = HarvestCleaning(meta.toDomain(), date, CleaningItem.parse(cleaned), CleaningCheck.parse(checked), agent, personId, notes)

fun HoneyCorrection.toEntity(syncedVersion: Int?) =
    HoneyCorrectionEntity(meta.toColumns(syncedVersion), batchId, date, jarGrams, jars, grams, reason.code, notes)

fun HoneyCorrectionEntity.toDomain() = HoneyCorrection(
    meta.toDomain(), batchId, date, jarGrams, jars, grams, decode(reason, "honey correction reason", HoneyCorrectionReason::fromCode), notes,
)
