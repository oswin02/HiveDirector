package de.oswaldpitscheider.hivedirector.core.model.sync.codec

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.OpeningDate
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RearingStepPlan
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.WeeklyOpening
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

// Format 28 (RS-21): the mating stations, rearing series and mating nucs of queen rearing, in the beekeeping file.

internal fun fieldsOf(record: MatingStation): List<Pair<String, JsonElement>> = listOf(
    "name" to record.name.json(),
    "number" to record.number.json(),
    "droneColony" to record.droneColony.json(),
    "droneLine" to record.droneLine.json(),
    "seasonStart" to record.seasonStart.json(),
    "seasonEnd" to record.seasonEnd.json(),
    // The weekday as its ISO number, 1 for Monday to 7 for Sunday; times as "HH:mm".
    "openings" to JsonArray(
        record.openings.map {
            JsonObject(linkedMapOf("weekday" to JsonPrimitive(it.weekday.value), "from" to it.from.toString().json(), "to" to it.to.toString().json()))
        },
    ),
    "openingDates" to JsonArray(
        record.openingDates.map {
            JsonObject(linkedMapOf("date" to it.date.json(), "from" to it.from.toString().json(), "to" to it.to.toString().json()))
        },
    ),
    "meetingPoint" to record.meetingPoint.json(),
    "feeCents" to record.feeCents.json(),
    "wardenName" to record.wardenName.json(),
    "wardenPhone" to record.wardenPhone.json(),
    "notes" to record.notes.json(),
)

internal fun decodeMatingStation(meta: RecordMeta, o: JsonObject) = MatingStation(
    meta, o.string("name"), o.stringOrNull("number"), o.stringOrNull("droneColony"), o.stringOrNull("droneLine"),
    o.dateOrNull("seasonStart"), o.dateOrNull("seasonEnd"),
    o.getValue("openings").jsonArray.map {
        val opening = it.jsonObject
        WeeklyOpening(DayOfWeek.of(opening.int("weekday")), opening.time("from"), opening.time("to"))
    },
    o.getValue("openingDates").jsonArray.map {
        val opening = it.jsonObject
        OpeningDate(opening.date("date"), opening.time("from"), opening.time("to"))
    },
    o.stringOrNull("meetingPoint"), o.intOrNull("feeCents"), o.stringOrNull("wardenName"), o.stringOrNull("wardenPhone"), o.stringOrNull("notes"),
)

internal fun fieldsOf(record: RearingSeries): List<Pair<String, JsonElement>> = listOf(
    "name" to record.name.json(),
    "graftDate" to record.graftDate.json(),
    "breederQueenId" to record.breederQueenId.json(),
    "breederText" to record.breederText.json(),
    "starterColonyId" to record.starterColonyId.json(),
    "finisherColonyId" to record.finisherColonyId.json(),
    "grafted" to record.grafted.json(),
    "accepted" to record.accepted.json(),
    "capped" to record.capped.json(),
    "hatched" to record.hatched.json(),
    "laying" to record.laying.json(),
    "steps" to JsonArray(
        record.steps.map { JsonObject(linkedMapOf("step" to it.step.json(), "day" to JsonPrimitive(it.day), "on" to JsonPrimitive(it.on))) },
    ),
    "matingStationId" to record.matingStationId.json(),
    "matingStationName" to record.matingStationName.json(),
    "droneColony" to record.droneColony.json(),
    "cancelledDate" to record.cancelledDate.json(),
    "notes" to record.notes.json(),
)

internal fun decodeRearingSeries(meta: RecordMeta, o: JsonObject) = RearingSeries(
    meta, o.string("name"), o.date("graftDate"), o.uuidOrNull("breederQueenId"), o.stringOrNull("breederText"),
    o.uuidOrNull("starterColonyId"), o.uuidOrNull("finisherColonyId"),
    o.intOrNull("grafted"), o.intOrNull("accepted"), o.intOrNull("capped"), o.intOrNull("hatched"), o.intOrNull("laying"),
    o.getValue("steps").jsonArray.map {
        val step = it.jsonObject
        RearingStepPlan(step.code("step", RearingStep::fromCode), step.int("day"), step.boolean("on"))
    },
    o.uuidOrNull("matingStationId"), o.stringOrNull("matingStationName"), o.stringOrNull("droneColony"), o.dateOrNull("cancelledDate"),
    o.stringOrNull("notes"),
)

internal fun fieldsOf(record: RearingCell): List<Pair<String, JsonElement>> = listOf(
    "seriesId" to record.seriesId.json(),
    "hiveId" to record.hiveId.json(),
    "label" to record.label.json(),
    "givenDate" to record.givenDate.json(),
    "outcome" to record.outcome.json(),
    "queenId" to record.queenId.json(),
)

internal fun decodeRearingCell(meta: RecordMeta, o: JsonObject) = RearingCell(
    meta, o.uuid("seriesId"), o.uuidOrNull("hiveId"), o.stringOrNull("label"), o.dateOrNull("givenDate"),
    o.code("outcome", RearingOutcome::fromCode), o.uuidOrNull("queenId"),
)

private fun JsonObject.time(key: String): LocalTime = LocalTime.parse(string(key))
