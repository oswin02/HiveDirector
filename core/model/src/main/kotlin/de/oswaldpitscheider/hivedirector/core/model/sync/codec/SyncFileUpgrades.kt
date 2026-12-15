package de.oswaldpitscheider.hivedirector.core.model.sync.codec

import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveStays
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypePrefixes
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem
import java.time.ZoneOffset
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * Upgrade steps for older sync files: the step at key n turns version n into n + 1. Format 1 has none: the app had
 * no users when format 2 replaced it, so a file of format 1 is not read (LO-03).
 */
internal object SyncFileUpgrades {
    val steps: Map<Int, (JsonObject) -> JsonObject> = mapOf(
        2 to ::upgradeFrom2,
        3 to ::upgradeFrom3,
        4 to ::upgradeFrom4,
        5 to ::upgradeFrom5,
        6 to ::upgradeFrom6,
        7 to ::upgradeFrom7,
        8 to ::upgradeFrom8,
        9 to ::upgradeFrom9,
        10 to ::upgradeFrom10,
        11 to ::upgradeFrom11,
        12 to ::upgradeFrom12,
        13 to ::upgradeFrom13,
        14 to ::upgradeFrom14,
        15 to ::upgradeFrom15,
        16 to ::upgradeFrom16,
        17 to ::upgradeFrom17,
        18 to ::upgradeFrom18,
        19 to ::upgradeFrom19,
        20 to ::upgradeFrom20,
        21 to ::upgradeFrom21,
        22 to ::upgradeFrom22,
        23 to ::upgradeFrom23,
        24 to ::upgradeFrom24,
        25 to ::upgradeFrom25,
        26 to ::upgradeFrom26,
        27 to ::upgradeFrom27,
        28 to ::upgradeFrom28,
    )

    /** WA-01 to WA-03: reminders become tasks, nothing has a person yet. WA-11: the apiary of a hive becomes a stay. */
    private fun upgradeFrom2(root: JsonObject): JsonObject {
        fun JsonElement.withNulls(vararg keys: String): JsonElement {
            val record = jsonObject
            // Tombstones keep only the common fields.
            if (record["deletedAt"] !is JsonNull) return record
            return JsonObject(record + keys.associateWith { JsonNull })
        }
        fun array(name: String, vararg keys: String) = JsonArray(root.getValue(name).jsonArray.map { it.withNulls(*keys) })
        val upgraded = LinkedHashMap(root)
        upgraded.remove("reminders")
        upgraded["inspections"] = array("inspections", "personId")
        upgraded["treatments"] = array("treatments", "personId")
        upgraded["persons"] = JsonArray(emptyList())
        upgraded["tasks"] = array("reminders", "apiaryId", "personId")
        // WA-11: the apiary of a live hive becomes an open stay from the day of the hive's last change.
        val hives = root.getValue("hives").jsonArray.map { it.jsonObject }
        upgraded["hives"] = JsonArray(hives.map { JsonObject(it - "apiaryId") })
        upgraded["hiveStays"] = JsonArray(
            hives.filter { it["deletedAt"] is JsonNull && it["apiaryId"] !is JsonNull }.map { hive ->
                val hiveId = hive.uuid("id")
                JsonObject(
                    linkedMapOf(
                        "id" to HiveStays.convertedStayId(hiveId).json(),
                        "version" to JsonPrimitive(1),
                        "updatedAt" to hive.getValue("updatedAt"),
                        "updatedBy" to hive.getValue("updatedBy"),
                        "deletedAt" to JsonNull,
                        "hiveId" to hiveId.json(),
                        "apiaryId" to hive.getValue("apiaryId"),
                        "from" to hive.instant("updatedAt").atZone(ZoneOffset.UTC).toLocalDate().json(),
                        "to" to JsonNull,
                    ),
                )
            },
        )
        return JsonObject(upgraded)
    }

    /** HT-01: no hive has a type yet, and there are no own types. */
    private fun upgradeFrom3(root: JsonObject): JsonObject {
        val upgraded = LinkedHashMap(root)
        upgraded["hives"] = JsonArray(
            root.getValue("hives").jsonArray.map { element ->
                val hive = element.jsonObject
                // Tombstones keep only the common fields.
                if (hive["deletedAt"] !is JsonNull) hive else JsonObject(hive + mapOf("type" to JsonNull, "ownTypeId" to JsonNull))
            },
        )
        upgraded["ownHiveTypes"] = JsonArray(emptyList())
        return JsonObject(upgraded)
    }

    /** TP-01: there are no templates yet. */
    private fun upgradeFrom4(root: JsonObject): JsonObject = JsonObject(root + ("templates" to JsonArray(emptyList())))

    /** HT-11, HT-12: no predefined type was changed yet, and honey can be removed from every own type. */
    private fun upgradeFrom5(root: JsonObject): JsonObject {
        val own = (root["ownHiveTypes"] as? JsonArray).orEmpty().map {
            JsonObject((it as JsonObject) + ("removalAllowed" to JsonPrimitive(true)) + ("combWeightGrams" to JsonNull))
        }
        val batches = (root["harvestBatches"] as? JsonArray).orEmpty().map {
            JsonObject((it as JsonObject) + ("containerId" to JsonNull) + ("emptiedOn" to JsonNull))
        }
        return JsonObject(root + ("harvestBatches" to JsonArray(batches)) + ("ownHiveTypes" to JsonArray(own)) + ("hiveTypeSettings" to JsonArray(emptyList())) + ("harvestRemovals" to JsonArray(emptyList())) + ("harvestExtractions" to JsonArray(emptyList())) + ("harvestContainers" to JsonArray(emptyList())))
    }

    /** Format 7 (HT-13, HT-14, HV-28): own types get a prefix from their name; nothing has a label size or a container type yet. */
    private fun upgradeFrom6(root: JsonObject): JsonObject {
        val sizes = mapOf("labelWidthMm" to JsonNull, "labelHeightMm" to JsonNull)
        val own = (root["ownHiveTypes"] as? JsonArray).orEmpty().map {
            val type = it as JsonObject
            val name = (type["name"] as? JsonPrimitive)?.content.orEmpty()
            JsonObject(type + ("prefix" to JsonPrimitive(HiveTypePrefixes.suggest(name))) + sizes)
        }
        val settings = (root["hiveTypeSettings"] as? JsonArray).orEmpty().map { JsonObject((it as JsonObject) + ("prefix" to JsonNull) + sizes) }
        val containers = (root["harvestContainers"] as? JsonArray).orEmpty().map { JsonObject((it as JsonObject) + ("typeId" to JsonNull)) }
        return JsonObject(
            root + ("ownHiveTypes" to JsonArray(own)) + ("hiveTypeSettings" to JsonArray(settings)) +
                ("harvestContainers" to JsonArray(containers)) + ("containerTypes" to JsonArray(emptyList())),
        )
    }

    /** Format 8 (HV-30): no task names a container yet. */
    private fun upgradeFrom7(root: JsonObject): JsonObject {
        val tasks = (root["tasks"] as? JsonArray).orEmpty().map { JsonObject((it as JsonObject) + ("containerId" to JsonNull)) }
        return JsonObject(root + ("tasks" to JsonArray(tasks)))
    }

    /** Format 9 (AT-12): no attachments and no purchases yet, and no treatment names a purchase. */
    private fun upgradeFrom8(root: JsonObject): JsonObject {
        val treatments = (root["treatments"] as? JsonArray).orEmpty().map { JsonObject((it as JsonObject) + ("purchaseId" to JsonNull)) }
        return JsonObject(
            root + ("treatments" to JsonArray(treatments)) + ("attachments" to JsonArray(emptyList())) + ("medicinePurchases" to JsonArray(emptyList())),
        )
    }

    /** Format 10 (BU-04, BU-09): the file says which area it holds, and there are no vehicles yet. */
    private fun upgradeFrom9(root: JsonObject): JsonObject =
        JsonObject(root + ("area" to JsonPrimitive(AREA_BEES)) + ("vehicles" to JsonArray(emptyList())))

    /**
     * Format 11 (HQ-12): no batch has a class or the mark, no extraction a water content, no attachment an analysis, and
     * there are no analyses yet. Tombstones keep only the common fields. A person file holds none of these.
     */
    private fun upgradeFrom10(root: JsonObject): JsonObject {
        if (root.stringOrNull("area") == AREA_PERSON) return root
        fun JsonElement.with(vararg fields: Pair<String, JsonElement>): JsonElement {
            val record = jsonObject
            return if (record["deletedAt"] !is JsonNull) record else JsonObject(record + fields)
        }
        fun array(name: String, vararg fields: Pair<String, JsonElement>) = JsonArray((root[name] as? JsonArray).orEmpty().map { it.with(*fields) })
        return JsonObject(
            root +
                ("harvestBatches" to array("harvestBatches", "qualityClass" to JsonNull, "qualityMark" to JsonPrimitive(false))) +
                ("harvestExtractions" to array("harvestExtractions", "waterMilli" to JsonNull)) +
                ("attachments" to array("attachments", "analysisId" to JsonNull)) +
                ("harvestAnalyses" to JsonArray(emptyList())) +
                ("harvestFillings" to JsonArray(emptyList())) +
                ("harvestLiquefactions" to JsonArray(emptyList())) +
                ("harvestCleanings" to JsonArray(emptyList())),
        )
    }

    /** Format 12 (AC-13): there are no contacts yet, and no apiary has one. Tombstones keep only the common fields. A person file holds none of these. */
    private fun upgradeFrom11(root: JsonObject): JsonObject {
        if (root.stringOrNull("area") == AREA_PERSON) return root
        val apiaries = (root["apiaries"] as? JsonArray).orEmpty().map { element ->
            val apiary = element.jsonObject
            if (apiary["deletedAt"] !is JsonNull) apiary else JsonObject(apiary + ("contactId" to JsonNull))
        }
        return JsonObject(root + ("apiaries" to JsonArray(apiaries)) + ("contacts" to JsonArray(emptyList())))
    }

    /**
     * Format 13 (ST-13, BU-11): no stock yet, no filling names an item and no attachment a booking. Tombstones keep only
     * the common fields. A person file holds none of these; there are no business files before format 13.
     */
    private fun upgradeFrom12(root: JsonObject): JsonObject {
        if (root.stringOrNull("area") == AREA_PERSON) return root
        fun array(name: String, vararg keys: String) = JsonArray(
            (root[name] as? JsonArray).orEmpty().map { element ->
                val record = element.jsonObject
                if (record["deletedAt"] !is JsonNull) record else JsonObject(record + keys.map { it to JsonNull })
            },
        )
        return JsonObject(
            root +
                ("harvestFillings" to array("harvestFillings", "jarItemId", "lidItemId", "labelItemId")) +
                ("attachments" to array("attachments", "bookingId")) +
                ("stockItems" to JsonArray(emptyList())) +
                ("stockBookings" to JsonArray(emptyList())),
        )
    }

    /**
     * Format 14 (QN-15): the queen fields of every live colony become a queen with an open assignment, as the database
     * migration makes them (same derived ids), and are removed from every colony. Only the beekeeping file has colonies.
     */
    private fun upgradeFrom13(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        val colonies = root.getValue("colonies").jsonArray.map { it.jsonObject }
        val starts = root.getValue("colonyPlacements").jsonArray.map { it.jsonObject }
            .filter { it["deletedAt"] is JsonNull }
            .groupBy({ it.uuid("colonyId") }, { it.date("from") })
        val takenOver = colonies.filter { it["deletedAt"] is JsonNull }.mapNotNull { colony ->
            val id = colony.uuid("id")
            Queens.takenOver(
                id, colony.intOrNull("queenYear"), colony.booleanOrNull("queenMarked"), colony.stringOrNull("queenNotes"),
                colony.instant("updatedAt"), colony.uuid("updatedBy"), starts[id].orEmpty(),
            )
        }
        val queenFields = setOf("queenYear", "queenMarked", "queenNotes")
        return JsonObject(
            root +
                ("colonies" to JsonArray(colonies.map { JsonObject(it - queenFields) })) +
                ("queens" to JsonArray(takenOver.map { encodeItem(SyncItem.Live(it.first)) })) +
                ("queenAssignments" to JsonArray(takenOver.map { encodeItem(SyncItem.Live(it.second)) })),
        )
    }

    /** Format 15 (BT-09 to BT-12): no tests yet and no colony excluded from breeding. Only the beekeeping file has these. */
    private fun upgradeFrom14(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        val colonies = root.getValue("colonies").jsonArray.map { it.jsonObject }
        return JsonObject(
            root +
                ("colonies" to JsonArray(colonies.map { if (it["deletedAt"] is JsonNull) JsonObject(it + ("breedingExclusion" to JsonNull)) else it })) +
                ("needleTests" to JsonArray(emptyList())) +
                ("sugarTests" to JsonArray(emptyList())),
        )
    }

    /** Format 16 (BT-01, BT-03): the breeding traits, empty, on every live inspection and inspection template. Only the beekeeping file has them. */
    private fun upgradeFrom15(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        val traits = listOf("gentleness", "calmness", "swarmTendency")
        fun array(name: String) = JsonArray(
            root.getValue(name).jsonArray.map { element ->
                val record = element.jsonObject
                if (record["deletedAt"] is JsonNull) JsonObject(record + traits.map { it to JsonNull }) else record
            },
        )
        return JsonObject(root + ("inspections" to array("inspections")) + ("templates" to array("templates")))
    }

    /** Format 17 (BT-06): no assessments yet. Only the beekeeping file has them. */
    private fun upgradeFrom16(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        return JsonObject(root + ("breedingAssessments" to JsonArray(emptyList())))
    }

    /** Format 18 (KO-01) adds the Körung results, empty. */
    private fun upgradeFrom17(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        return JsonObject(root + ("koerungResults" to JsonArray(emptyList())))
    }

    /** Format 19 (KO-05) gives every attachment of the beekeeping and the business file the owner `koerungId`, empty. */
    private fun upgradeFrom18(root: JsonObject): JsonObject {
        if (root.stringOrNull("area") == AREA_PERSON) return root
        val attachments = JsonArray(
            (root["attachments"] as? JsonArray).orEmpty().map { element ->
                val record = element.jsonObject
                if (record["deletedAt"] !is JsonNull) record else JsonObject(record + ("koerungId" to JsonNull))
            },
        )
        return JsonObject(root + ("attachments" to attachments))
    }

    /** Format 20 (CF-09) adds the colony formations, empty. */
    private fun upgradeFrom19(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        return JsonObject(root + ("colonyFormations" to JsonArray(emptyList())))
    }

    /** Format 21 (IN-14, TP-04): the combs given and taken, empty, on every live inspection and inspection template. Only the beekeeping file has them. */
    private fun upgradeFrom20(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        fun array(name: String) = JsonArray(
            root.getValue(name).jsonArray.map { element ->
                val record = element.jsonObject
                if (record["deletedAt"] is JsonNull) JsonObject(record + COMB_FIELDS.map { it to JsonNull }) else record
            },
        )
        return JsonObject(root + ("inspections" to array("inspections")) + ("templates" to array("templates")))
    }

    /**
     * Format 22 (CB-08): the combs of each live inspection become a record of combs and boxes with an id derived from
     * the inspection's, as the database migration to version 23 makes it; inspections and templates lose the fields.
     */
    private fun upgradeFrom21(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        val inspections = root.getValue("inspections").jsonArray.map { it.jsonObject }
        val made = inspections.filter { it["deletedAt"] is JsonNull && COMB_FIELDS.any { field -> it.intOrNull(field) != null } }.map { inspection ->
            JsonObject(
                linkedMapOf(
                    "id" to CombChange.idFromInspection(inspection.uuid("id")).json(),
                    "version" to JsonPrimitive(1),
                    "updatedAt" to inspection.getValue("updatedAt"),
                    "updatedBy" to inspection.getValue("updatedBy"),
                    "deletedAt" to JsonNull,
                    "colonyId" to inspection.getValue("colonyId"),
                    "hiveId" to inspection.getValue("hiveId"),
                    "date" to inspection.getValue("date"),
                ) + COMB_FIELDS.associateWith { inspection.getValue(it) } + linkedMapOf(
                    "droneFramesChange" to JsonNull,
                    "honeySupersChange" to JsonNull,
                    "droneBroodCut" to JsonPrimitive(false),
                    "personId" to inspection.getValue("personId"),
                    "notes" to JsonNull,
                ),
            )
        }
        fun withoutCombs(name: String) = JsonArray(root.getValue(name).jsonArray.map { JsonObject(it.jsonObject - COMB_FIELDS.toSet()) })
        return JsonObject(root + ("inspections" to withoutCombs("inspections")) + ("templates" to withoutCombs("templates")) + ("combChanges" to JsonArray(made)))
    }

    /** Format 23 (RM-42): no colony has a skipped inspection. Only the beekeeping file has colonies. */
    private fun upgradeFrom22(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        val colonies = root.getValue("colonies").jsonArray.map { it.jsonObject }
        return JsonObject(
            root + ("colonies" to JsonArray(colonies.map { if (it["deletedAt"] is JsonNull) JsonObject(it + ("inspectionSkippedOn" to JsonNull)) else it })),
        )
    }

    /** Format 24 (SY-22): the beekeeping file lists no year files yet. Person and business files have none. */
    private fun upgradeFrom23(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        return JsonObject(root + ("yearFiles" to JsonObject(emptyMap())))
    }

    /** Format 25 (TT-06, VL-07, ADR 0092): no time entry and no trip has a creating device. Only person files have them. */
    private fun upgradeFrom24(root: JsonObject): JsonObject {
        if (root.stringOrNull("area") != AREA_PERSON) return root
        fun JsonElement.withCreatedBy(): JsonElement = if (jsonObject["deletedAt"] is JsonNull) JsonObject(jsonObject + ("createdBy" to JsonNull)) else this
        fun JsonObject.withNullIn(key: String): Map<String, JsonElement> =
            (this[key] as? JsonArray)?.let { mapOf(key to JsonArray(it.map { record -> record.withCreatedBy() })) }.orEmpty()
        return JsonObject(root + root.withNullIn("timeEntries") + root.withNullIn("trips"))
    }

    /**
     * Format 26 (FD-15): no feedings yet, and the templates have no feeding fields. Only the beekeeping file and its
     * year files have feedings; the year files hold no templates.
     */
    private fun upgradeFrom25(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        val upgraded = LinkedHashMap(root)
        upgraded["feedings"] = JsonArray(emptyList())
        (root["templates"] as? JsonArray)?.let { templates ->
            upgraded["templates"] = JsonArray(
                templates.map {
                    if (it.jsonObject["deletedAt"] is JsonNull) JsonObject(it.jsonObject + mapOf("feed" to JsonNull, "unit" to JsonNull, "amountMilli" to JsonNull)) else it
                },
            )
        }
        return JsonObject(upgraded)
    }

    /** Format 27 (CA-17): no events yet. Only the beekeeping file has them (events are no kind of the year files, SY-22). */
    private fun upgradeFrom26(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        val upgraded = LinkedHashMap(root)
        upgraded["calendarEvents"] = JsonArray(emptyList())
        return JsonObject(upgraded)
    }

    /**
     * Format 28 (RS-21): no mating stations, series or mating nucs yet, and no task, queen or colony formation names a
     * series. Only the beekeeping file has them; its year files hold none of these kinds (SY-22).
     */
    private fun upgradeFrom27(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        val upgraded = LinkedHashMap(root)
        fun withNulls(name: String, vararg keys: String) {
            val records = root[name] as? JsonArray ?: return
            upgraded[name] = JsonArray(
                records.map { record ->
                    if (record.jsonObject["deletedAt"] is JsonNull) JsonObject(record.jsonObject + keys.associateWith { JsonNull }) else record
                },
            )
        }
        withNulls("tasks", "rearingSeriesId", "rearingStep")
        withNulls("queens", "rearingSeriesId")
        withNulls("colonyFormations", "rearingSeriesId")
        upgraded["matingStations"] = JsonArray(emptyList())
        upgraded["rearingSeries"] = JsonArray(emptyList())
        upgraded["rearingCells"] = JsonArray(emptyList())
        return JsonObject(upgraded)
    }

    /** Format 29 (VL-10): no trip starts or ends at home yet. Only the person files have trips. */
    private fun upgradeFrom28(root: JsonObject): JsonObject {
        if (root.stringOrNull("area") != AREA_PERSON) return root
        val trips = root["trips"] as? JsonArray ?: return root
        val atHome = mapOf("fromHome" to JsonPrimitive(false), "toHome" to JsonPrimitive(false))
        return JsonObject(root + ("trips" to JsonArray(trips.map { if (it.jsonObject["deletedAt"] is JsonNull) JsonObject(it.jsonObject + atHome) else it })))
    }
}
