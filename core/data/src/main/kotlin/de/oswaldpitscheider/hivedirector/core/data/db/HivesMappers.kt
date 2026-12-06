package de.oswaldpitscheider.hivedirector.core.data.db

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import java.util.UUID

// Domain record ↔ table row. syncedVersion is device-local and exists only in the row.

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

fun HiveTypeSetting.toEntity(syncedVersion: Int?) = HiveTypeSettingEntity(
    meta.toColumns(syncedVersion), code.code, name, colour?.code, removalAllowed, combWeight?.value, prefix, labelSize?.widthMm, labelSize?.heightMm,
)

fun HiveTypeSettingEntity.toDomain() = HiveTypeSetting(
    meta.toDomain(), decode(code, "hive type", HiveType::fromCode), name, colour?.let { decode(it, "label colour", LabelColour::fromCode) },
    removalAllowed, combWeightGrams?.let(::Grams), prefix, labelSize(labelWidthMm, labelHeightMm),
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

fun ColonyPlacement.toEntity(syncedVersion: Int?) =
    ColonyPlacementEntity(meta.toColumns(syncedVersion), colonyId, hiveId, from, to)

fun ColonyPlacementEntity.toDomain() = ColonyPlacement(meta.toDomain(), colonyId, hiveId, fromDate, toDate)

fun HiveStay.toEntity(syncedVersion: Int?) = HiveStayEntity(meta.toColumns(syncedVersion), hiveId, apiaryId, from, to)

fun HiveStayEntity.toDomain() = HiveStay(meta.toDomain(), hiveId, apiaryId, fromDate, toDate)
