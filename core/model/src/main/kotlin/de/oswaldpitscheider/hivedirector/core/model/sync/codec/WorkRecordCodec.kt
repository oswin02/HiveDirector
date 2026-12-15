package de.oswaldpitscheider.hivedirector.core.model.sync.codec

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int

// The records of vehicles, working times and trips, written to and read from the sync file.

// Format 10 (VL-01, TT-01, VL-02).
internal fun fieldsOf(record: Vehicle): List<Pair<String, JsonElement>> = listOf(
    "name" to record.name.json(),
    "plate" to record.plate.json(),
    "active" to JsonPrimitive(record.active),
)

internal fun decodeVehicle(meta: RecordMeta, o: JsonObject) = Vehicle(meta, o.string("name"), o.stringOrNull("plate"), o.boolean("active"))

internal fun fieldsOf(record: TimeEntry): List<Pair<String, JsonElement>> = listOf(
    "personId" to record.personId.json(),
    "date" to record.date.json(),
    "durationMinutes" to JsonPrimitive(record.durationMinutes),
    "activity" to record.activity.code.json(),
    "apiaryId" to record.apiaryId.json(),
    "colonyId" to record.colonyId.json(),
    "notes" to record.notes.json(),
    "createdBy" to record.createdBy.json(),
)

internal fun decodeTimeEntry(meta: RecordMeta, o: JsonObject) = TimeEntry(
    meta, o.uuid("personId"), o.date("date"), o.int("durationMinutes"), o.code("activity", ActivityType::fromCode),
    o.uuidOrNull("apiaryId"), o.uuidOrNull("colonyId"), o.stringOrNull("notes"), o.uuidOrNull("createdBy"),
)

internal fun fieldsOf(record: Trip): List<Pair<String, JsonElement>> = listOf(
    "personId" to record.personId.json(),
    "vehicleId" to record.vehicleId.json(),
    "date" to record.date.json(),
    "distanceKm" to JsonPrimitive(record.distanceKm),
    "startKm" to record.startKm.json(),
    "endKm" to record.endKm.json(),
    "fromApiaryId" to record.fromApiaryId.json(),
    "fromText" to record.fromText.json(),
    "toApiaryId" to record.toApiaryId.json(),
    "toText" to record.toText.json(),
    "purpose" to record.purpose.json(),
    "createdBy" to record.createdBy.json(),
    "fromHome" to JsonPrimitive(record.fromHome),
    "toHome" to JsonPrimitive(record.toHome),
)

internal fun decodeTrip(meta: RecordMeta, o: JsonObject) = Trip(
    meta, o.uuid("personId"), o.uuid("vehicleId"), o.date("date"), o.int("distanceKm"), o.intOrNull("startKm"), o.intOrNull("endKm"),
    o.uuidOrNull("fromApiaryId"), o.stringOrNull("fromText"), o.uuidOrNull("toApiaryId"), o.stringOrNull("toText"), o.stringOrNull("purpose"), o.uuidOrNull("createdBy"), o.boolean("fromHome"), o.boolean("toHome"),
)
