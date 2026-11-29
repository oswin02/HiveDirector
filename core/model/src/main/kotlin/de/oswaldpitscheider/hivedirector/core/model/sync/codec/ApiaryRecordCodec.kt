package de.oswaldpitscheider.hivedirector.core.model.sync.codec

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
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean

// The records of apiaries, hives, colonies, contacts and own or changed hive types, written to and read from the sync file.

internal fun fieldsOf(record: Apiary): List<Pair<String, JsonElement>> = listOf(
    "name" to record.name.json(),
    "locationText" to record.locationText.json(),
    "latitude" to JsonPrimitive(record.latitude),
    "longitude" to JsonPrimitive(record.longitude),
    "notes" to record.notes.json(),
    // Format 12 (AC-05): the owner of the land.
    "contactId" to record.contactId.json(),
)

internal fun decodeApiary(meta: RecordMeta, o: JsonObject) = Apiary(
    meta, o.string("name"), o.stringOrNull("locationText"), o.doubleOrNull("latitude"),
    o.doubleOrNull("longitude"), o.stringOrNull("notes"), o.uuidOrNull("contactId"),
)

// Format 3: the apiary of a hive is in its stays (WA-11). Format 4: its type (HT-01).
internal fun fieldsOf(record: Hive): List<Pair<String, JsonElement>> = listOf(
    "number" to record.number.value.json(),
    "name" to record.name.json(),
    "status" to record.status.json(),
    "notes" to record.notes.json(),
    "type" to record.type.json(),
    "ownTypeId" to record.ownTypeId.json(),
)

internal fun decodeHive(meta: RecordMeta, o: JsonObject) = Hive(
    meta, HiveNumber(o.string("number")), o.stringOrNull("name"), apiaryId = null,
    status = o.code("status", HiveStatus::fromCode), notes = o.stringOrNull("notes"),
    type = o.codeOrNull("type", HiveType::fromCode), ownTypeId = o.uuidOrNull("ownTypeId"),
)

internal fun fieldsOf(record: Colony): List<Pair<String, JsonElement>> = listOf(
    "name" to record.name.json(),
    "origin" to record.origin.json(),
    "originNotes" to record.originNotes.json(),
    "status" to record.status.json(),
    "inspectionIntervalDays" to JsonPrimitive(record.inspectionIntervalDays),
    "notes" to record.notes.json(),
    "breedingExclusion" to record.breedingExclusion.json(),
    "inspectionSkippedOn" to record.inspectionSkippedOn.json(),
)

internal fun decodeColony(meta: RecordMeta, o: JsonObject) = Colony(
    meta, o.stringOrNull("name"), o.codeOrNull("origin", ColonyOrigin::fromCode), o.stringOrNull("originNotes"),
    o.code("status", ColonyStatus::fromCode), o.intOrNull("inspectionIntervalDays"), o.stringOrNull("notes"),
    o.codeOrNull("breedingExclusion", BreedingExclusion::fromCode), o.dateOrNull("inspectionSkippedOn"),
)

internal fun fieldsOf(record: HiveStay): List<Pair<String, JsonElement>> = listOf(
    "hiveId" to record.hiveId.json(),
    "apiaryId" to record.apiaryId.json(),
    "from" to record.from.json(),
    "to" to record.to.json(),
)

internal fun decodeHiveStay(meta: RecordMeta, o: JsonObject) = HiveStay(meta, o.uuid("hiveId"), o.uuid("apiaryId"), o.date("from"), o.dateOrNull("to"))

internal fun fieldsOf(record: ColonyPlacement): List<Pair<String, JsonElement>> = listOf(
    "colonyId" to record.colonyId.json(),
    "hiveId" to record.hiveId.json(),
    "from" to record.from.json(),
    "to" to record.to.json(),
)

internal fun decodeColonyPlacement(meta: RecordMeta, o: JsonObject) = ColonyPlacement(
    meta, o.uuid("colonyId"), o.uuid("hiveId"), o.date("from"), o.dateOrNull("to"),
)

// Format 11 (HQ-13): a cleaning of the extraction room; the sets are texts of codes.
// Format 12 (AC-01): the owner of the land under apiaries.
internal fun fieldsOf(record: Contact): List<Pair<String, JsonElement>> = listOf("name" to record.name.json(), "phone" to record.phone.json(), "notes" to record.notes.json())

internal fun decodeContact(meta: RecordMeta, o: JsonObject) = Contact(meta, o.string("name"), o.string("phone"), o.stringOrNull("notes"))

internal fun fieldsOf(record: OwnHiveType): List<Pair<String, JsonElement>> = listOf(
    "name" to record.name.json(),
    "colour" to record.colour.json(),
    "removalAllowed" to JsonPrimitive(record.removalAllowed),
    "combWeightGrams" to record.combWeight?.value.json(),
    // Format 7 (HT-13, HT-14).
    "prefix" to record.prefix.json(),
) + record.labelSize.json()

internal fun decodeOwnHiveType(meta: RecordMeta, o: JsonObject) = OwnHiveType(
    meta, o.string("name"), o.code("colour", LabelColour::fromCode), o.boolean("removalAllowed"), o.intOrNull("combWeightGrams")?.let(::Grams),
    o.string("prefix"), o.labelSize(),
)

// Format 6 (HT-11): a null field keeps the default of the type.
internal fun fieldsOf(record: HiveTypeSetting): List<Pair<String, JsonElement>> = listOf(
    "code" to record.code.json(),
    "name" to record.name.json(),
    "colour" to record.colour.json(),
    "removalAllowed" to record.removalAllowed.json(),
    "combWeightGrams" to record.combWeight?.value.json(),
    // Format 7 (HT-13, HT-14).
    "prefix" to record.prefix.json(),
) + record.labelSize.json()

internal fun decodeHiveTypeSetting(meta: RecordMeta, o: JsonObject) = HiveTypeSetting(
    meta, o.code("code", HiveType::fromCode), o.stringOrNull("name"), o.codeOrNull("colour", LabelColour::fromCode),
    o.booleanOrNull("removalAllowed"), o.intOrNull("combWeightGrams")?.let(::Grams), o.stringOrNull("prefix"), o.labelSize(),
)
