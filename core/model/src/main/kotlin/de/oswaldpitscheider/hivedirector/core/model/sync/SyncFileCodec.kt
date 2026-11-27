package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.CombKind
import de.oswaldpitscheider.hivedirector.core.model.orNullIfZero
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungKind
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.TraitScore
import de.oswaldpitscheider.hivedirector.core.model.QueenBreed
import de.oswaldpitscheider.hivedirector.core.model.QueenFather
import de.oswaldpitscheider.hivedirector.core.model.QueenMating
import de.oswaldpitscheider.hivedirector.core.model.QueenOrigin
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.BreedingExclusion
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.AttachmentKind
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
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
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.LabelColour
import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.QualityClass
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.StableCode
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.TemplateKind
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveStays
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypePrefixes
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Sync file ↔ JSON text, see docs/04-architecture/sync-format.md.
 * The output is deterministic: fixed key order, records sorted by id, devices by device ID.
 */
object SyncFileCodec {
    const val FORMAT = "hivedirector-sync"
    /**
     * Format 4: format 2 (LO-03, ADR 0032: compact JSON, compressed by [SyncFileCompression] in the folder) with the
     * record kinds of working at the apiary (format 3), the hive types (sync format, "Format 4", ADR 0042) and the
     * templates (format 5, TP-01).
     */
    const val FORMAT_VERSION = 27

    /**
     * Upgrade steps for older files: the step at key n turns version n into n + 1. Format 1 has none: the app had
     * no users when format 2 replaced it, so a file of format 1 is not read (LO-03).
     */
    private val upgrades: Map<Int, (JsonObject) -> JsonObject> = mapOf(2 to ::upgradeFrom2, 3 to ::upgradeFrom3, 4 to ::upgradeFrom4, 5 to ::upgradeFrom5, 6 to ::upgradeFrom6, 7 to ::upgradeFrom7, 8 to ::upgradeFrom8, 9 to ::upgradeFrom9, 10 to ::upgradeFrom10, 11 to ::upgradeFrom11, 12 to ::upgradeFrom12, 13 to ::upgradeFrom13, 14 to ::upgradeFrom14, 15 to ::upgradeFrom15, 16 to ::upgradeFrom16, 17 to ::upgradeFrom17, 18 to ::upgradeFrom18, 19 to ::upgradeFrom19, 20 to ::upgradeFrom20, 21 to ::upgradeFrom21, 22 to ::upgradeFrom22, 23 to ::upgradeFrom23, 24 to ::upgradeFrom24, 25 to ::upgradeFrom25, 26 to ::upgradeFrom26)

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

    /** IN-14: the comb fields of inspections and inspection templates in format 21. */
    private val COMB_FIELDS = listOf("combsChange", "foundationChange", "broodCombsChange", "foodCombsChange")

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

    /** Format 27 (CA-17): no events yet. Only the beekeeping file has them (events are no kind of the year files, SY-22). */
    private fun upgradeFrom26(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        val upgraded = LinkedHashMap(root)
        upgraded["calendarEvents"] = JsonArray(emptyList())
        return JsonObject(upgraded)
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

    /** Format 25 (TT-06, VL-07, ADR 0092): no time entry and no trip has a creating device. Only person files have them. */
    private fun upgradeFrom24(root: JsonObject): JsonObject {
        if (root.stringOrNull("area") != AREA_PERSON) return root
        fun JsonElement.withCreatedBy(): JsonElement = if (jsonObject["deletedAt"] is JsonNull) JsonObject(jsonObject + ("createdBy" to JsonNull)) else this
        fun JsonObject.withNullIn(key: String): Map<String, JsonElement> =
            (this[key] as? JsonArray)?.let { mapOf(key to JsonArray(it.map { record -> record.withCreatedBy() })) }.orEmpty()
        return JsonObject(root + root.withNullIn("timeEntries") + root.withNullIn("trips"))
    }

    /** Format 24 (SY-22): the beekeeping file lists no year files yet. Person and business files have none. */
    private fun upgradeFrom23(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        return JsonObject(root + ("yearFiles" to JsonObject(emptyMap())))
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

    /** CB-02: the synced fields of [CombChanges], in the order of [CombKind]. */
    private val CHANGE_FIELDS = COMB_FIELDS + listOf("droneFramesChange", "honeySupersChange")

    private fun CombChanges.json(): List<Pair<String, JsonPrimitive>> =
        CHANGE_FIELDS.zip(CombKind.entries).map { (field, kind) -> field to JsonPrimitive(get(kind).orNullIfZero()) }

    private fun JsonObject.combChanges() = CombChanges.of(*CHANGE_FIELDS.map { intOrNull(it) }.toTypedArray())

    /** Format 20 (CF-09) adds the colony formations, empty. */
    private fun upgradeFrom19(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        return JsonObject(root + ("colonyFormations" to JsonArray(emptyList())))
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

    /** Format 18 (KO-01) adds the Körung results, empty. */
    private fun upgradeFrom17(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        return JsonObject(root + ("koerungResults" to JsonArray(emptyList())))
    }

    private fun upgradeFrom16(root: JsonObject): JsonObject {
        val area = root.stringOrNull("area")
        if (area == AREA_PERSON || area == AREA_BUSINESS) return root
        return JsonObject(root + ("breedingAssessments" to JsonArray(emptyList())))
    }

    private const val AREA_BEES = "bees"
    private const val AREA_PERSON = "person"
    private const val AREA_BUSINESS = "business"

    /** The oldest version that is still read. */
    private const val OLDEST_READ = 2

    private val json = Json

    private val instantFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

    fun encode(file: SyncFile): String {
        val root = LinkedHashMap<String, JsonElement>()
        root["format"] = JsonPrimitive(FORMAT)
        root["formatVersion"] = JsonPrimitive(FORMAT_VERSION)
        when (val area = file.area) {
            SyncArea.Bees, is SyncArea.BeesYear -> root["area"] = JsonPrimitive(AREA_BEES)
            is SyncArea.Person -> {
                root["area"] = JsonPrimitive(AREA_PERSON)
                root["personId"] = area.id.json()
            }
            SyncArea.Business -> root["area"] = JsonPrimitive(AREA_BUSINESS)
        }
        root["writtenAt"] = file.writtenAt.json()
        root["writtenBy"] = file.writtenBy.json()
        if (file.area !is SyncArea.BeesYear) {
            root["devices"] = JsonObject(
                file.devices.entries.sortedBy { it.key.toString() }
                    .associate { (device, lastSync) -> device.toString() to JsonObject(mapOf("lastSyncAt" to lastSync.json())) },
            )
        }
        if (file.area == SyncArea.Bees) {
            root["yearFiles"] = JsonObject(file.yearFiles.entries.sortedBy { it.key }.associate { (year, hash) -> year.toString() to JsonPrimitive(hash) })
        }
        kindsOf(file.area).forEach { kind ->
            root[kind.arrayName] = JsonArray(
                file.items.filter { it.kind == kind && belongsTo(file.area, it) }.sortedBy { it.meta.id.toString() }.map(::encodeItem),
            )
        }
        return json.encodeToString(JsonObject.serializer(), JsonObject(root)) + "\n"
    }

    /**
     * The record kinds a file of [area] holds: the personal ones in a person file, the business ones and the receipts of
     * bookings in the business file (BU-11), all others in the beekeeping file.
     */
    private fun kindsOf(area: SyncArea): List<RecordKind> = when (area) {
        SyncArea.Bees -> RecordKind.entries.filter { !it.personal && !it.business }
        is SyncArea.BeesYear -> YearSplit.KINDS
        is SyncArea.Person -> RecordKind.entries.filter { it.personal }
        SyncArea.Business -> RecordKind.entries.filter { it.business } + RecordKind.ATTACHMENT
    }

    /**
     * BU-04: a person file holds only the records of its person. BU-11: a receipt of a booking lies in the business
     * file, every other attachment in the beekeeping file. A tombstone has no content to tell, it is kept.
     */
    private fun belongsTo(area: SyncArea, item: SyncItem): Boolean {
        if (item !is SyncItem.Live) return true
        return when (val record = item.record) {
            is TimeEntry -> area is SyncArea.Person && record.personId == area.id
            is Trip -> area is SyncArea.Person && record.personId == area.id
            is Attachment -> (record.bookingId != null) == (area == SyncArea.Business)
            else -> true
        }
    }

    /** Reads the file of the [expected] area; a file of another area, or of another person, is damaged for this folder (BU-04). */
    fun decode(text: String, expected: SyncArea = SyncArea.Bees): SyncDecodeResult {
        // The file comes from outside: anything that does not match the format makes it damaged.
        val root = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (_: SerializationException) {
            null
        } ?: return SyncDecodeResult.Damaged("no JSON object")
        if ((root["format"] as? JsonPrimitive)?.takeIf { it.isString }?.content != FORMAT) return SyncDecodeResult.Damaged("not a HiveDirector file")
        val version = (root["formatVersion"] as? JsonPrimitive)?.takeIf { !it.isString }?.content?.toIntOrNull()
            ?: return SyncDecodeResult.Damaged("no format version")
        if (version > FORMAT_VERSION) return SyncDecodeResult.TooNew(version)
        if (version < OLDEST_READ) return SyncDecodeResult.Damaged("format version $version is no longer read")
        return try {
            val current = (version until FORMAT_VERSION).fold(root) { content, from -> upgrades.getValue(from)(content) }
            if (areaOf(current) != (if (expected is SyncArea.BeesYear) SyncArea.Bees else expected)) return SyncDecodeResult.Damaged("file of another area")
            SyncDecodeResult.Ok(read(current, expected))
        } catch (e: RuntimeException) {
            // Only the kind of error: parser messages may quote the file and with it content of records (ER-02).
            SyncDecodeResult.Damaged("records unreadable (${e::class.qualifiedName})")
        }
    }

    private fun areaOf(root: JsonObject): SyncArea? = when (root.stringOrNull("area")) {
        AREA_BEES -> SyncArea.Bees
        AREA_PERSON -> root.uuidOrNull("personId")?.let { SyncArea.Person(it) }
        AREA_BUSINESS -> SyncArea.Business
        else -> null
    }

    private fun read(root: JsonObject, area: SyncArea): SyncFile = SyncFile(
        writtenAt = root.instantOrNull("writtenAt"),
        writtenBy = root.uuidOrNull("writtenBy"),
        devices = (root["devices"] as? JsonObject).orEmpty().entries.associate { (device, entry) ->
            UUID.fromString(device) to entry.jsonObject.instant("lastSyncAt")
        },
        items = kindsOf(area).flatMap { kind ->
            root.getValue(kind.arrayName).jsonArray.map { decodeItem(kind, it.jsonObject) }
        }.filter { belongsTo(area, it) },
        area = area,
        yearFiles = (root["yearFiles"] as? JsonObject).orEmpty().entries.associate { (year, hash) -> year.toInt() to hash.jsonPrimitive.content },
    )

    // --- Records ---

    private fun encodeItem(item: SyncItem): JsonObject {
        val meta = item.meta
        val fields = linkedMapOf(
            "id" to meta.id.json(),
            "version" to JsonPrimitive(meta.version),
            "updatedAt" to meta.updatedAt.json(),
            "updatedBy" to meta.updatedBy.json(),
            "deletedAt" to meta.deletedAt.json(),
        )
        // Tombstones keep only the common fields.
        if (item is SyncItem.Live && !meta.isDeleted) fields += content(item.record)
        return JsonObject(fields)
    }

    private fun content(record: SyncedRecord): List<Pair<String, JsonElement>> = when (record) {
        is Apiary -> listOf(
            "name" to record.name.json(),
            "locationText" to record.locationText.json(),
            "latitude" to JsonPrimitive(record.latitude),
            "longitude" to JsonPrimitive(record.longitude),
            "notes" to record.notes.json(),
            // Format 12 (AC-05): the owner of the land.
            "contactId" to record.contactId.json(),
        )
        // Format 3: the apiary of a hive is in its stays (WA-11). Format 4: its type (HT-01).
        is Hive -> listOf(
            "number" to record.number.value.json(),
            "name" to record.name.json(),
            "status" to record.status.json(),
            "notes" to record.notes.json(),
            "type" to record.type.json(),
            "ownTypeId" to record.ownTypeId.json(),
        )
        is Colony -> listOf(
            "name" to record.name.json(),
            "origin" to record.origin.json(),
            "originNotes" to record.originNotes.json(),
            "status" to record.status.json(),
            "inspectionIntervalDays" to JsonPrimitive(record.inspectionIntervalDays),
            "notes" to record.notes.json(),
            "breedingExclusion" to record.breedingExclusion.json(),
            "inspectionSkippedOn" to record.inspectionSkippedOn.json(),
        )
        is HiveStay -> listOf(
            "hiveId" to record.hiveId.json(),
            "apiaryId" to record.apiaryId.json(),
            "from" to record.from.json(),
            "to" to record.to.json(),
        )
        is ColonyPlacement -> listOf(
            "colonyId" to record.colonyId.json(),
            "hiveId" to record.hiveId.json(),
            "from" to record.from.json(),
            "to" to record.to.json(),
        )
        is Inspection -> listOf(
            "colonyId" to record.colonyId.json(),
            "hiveId" to record.hiveId.json(),
            "date" to record.date.json(),
            "strength" to JsonPrimitive(record.strength?.value),
            "broodFrames" to JsonPrimitive(record.broodFrames),
            "eggsSeen" to JsonPrimitive(record.eggsSeen),
            "openBroodSeen" to JsonPrimitive(record.openBroodSeen),
            "cappedBroodSeen" to JsonPrimitive(record.cappedBroodSeen),
            "queenSeen" to JsonPrimitive(record.queenSeen),
            "queenCells" to record.queenCells.json(),
            "queenlessSuspected" to JsonPrimitive(record.queenlessSuspected),
            "foodStores" to JsonPrimitive(record.foodStores?.value),
            "notes" to record.notes.json(),
            "personId" to record.personId.json(),
            "gentleness" to JsonPrimitive(record.gentleness?.halves),
            "calmness" to JsonPrimitive(record.calmness?.halves),
            "swarmTendency" to JsonPrimitive(record.swarmTendency?.halves),
        )
        is Treatment -> listOf(
            "colonyId" to record.colonyId.json(),
            "date" to record.date.json(),
            "endDate" to record.endDate.json(),
            "product" to record.product.json(),
            "dose" to record.dose.json(),
            "withdrawalDays" to JsonPrimitive(record.withdrawalDays),
            "notes" to record.notes.json(),
            "personId" to record.personId.json(),
            "purchaseId" to record.purchaseId.json(),
        )
        is HarvestBatch -> listOf(
            "code" to record.code.json(),
            "date" to record.date.json(),
            "extractorName" to record.extractorName.json(),
            "honeyType" to record.honeyType.json(),
            "notes" to record.notes.json(),
            "containerId" to record.containerId.json(),
            "emptiedOn" to record.emptiedOn.json(),
            "qualityClass" to record.qualityClass.json(),
            "qualityMark" to JsonPrimitive(record.qualityMark),
        )
        // Format 11 (HQ-03): a lab analysis of a batch.
        is HarvestAnalysis -> listOf(
            "batchId" to record.batchId.json(),
            "date" to record.date.json(),
            "lab" to record.lab.json(),
            "waterMilli" to record.waterMilli.json(),
            "hmfMilli" to record.hmfMilli.json(),
            "diastaseMilli" to record.diastaseMilli.json(),
            "sugarSumMilli" to record.sugarSumMilli.json(),
            "sucroseMilli" to record.sucroseMilli.json(),
            "insolubleMilli" to record.insolubleMilli.json(),
            "freeAcidsMilli" to record.freeAcidsMilli.json(),
            "conductivityMilli" to record.conductivityMilli.json(),
            "notes" to record.notes.json(),
        )
        // Format 11 (HQ-07): honey filled into jars.
        is HarvestFilling -> listOf(
            "batchId" to record.batchId.json(),
            "date" to record.date.json(),
            "jars" to JsonPrimitive(record.jars),
            "labelFrom" to record.labelFrom.json(),
            "labelTo" to record.labelTo.json(),
            "jarGrams" to record.jarGrams.json(),
            "jarItemId" to record.jarItemId.json(),
            "lidItemId" to record.lidItemId.json(),
            "labelItemId" to record.labelItemId.json(),
            "notes" to record.notes.json(),
        )
        // Format 11 (HQ-09): honey warmed to make it liquid again.
        is HarvestLiquefaction -> listOf(
            "batchId" to record.batchId.json(),
            "date" to record.date.json(),
            "honeyCelsius" to JsonPrimitive(record.honeyCelsius),
            "device" to record.device.json(),
            "deviceCelsius" to record.deviceCelsius.json(),
            "notes" to record.notes.json(),
        )
        // Format 11 (HQ-13): a cleaning of the extraction room; the sets are texts of codes.
        // Format 12 (AC-01): the owner of the land under apiaries.
        is Contact -> listOf("name" to record.name.json(), "phone" to record.phone.json(), "notes" to record.notes.json())
        // Format 13 (ST-01, ST-05): the stock, in the beekeeping file.
        is StockItem -> listOf(
            "name" to record.name.json(),
            "kind" to record.kind.code.json(),
            "unit" to record.unit.code.json(),
            "minimumMilli" to record.minimumMilli.json(),
            "place" to record.place.json(),
            "active" to JsonPrimitive(record.active),
            "notes" to record.notes.json(),
        )
        // Format 14 (QN-01, QN-10): the queens and their assignments, in the beekeeping file.
        is Queen -> listOf(
            "studbookNumber" to record.studbookNumber.json(),
            "year" to record.year.json(),
            "marked" to record.marked.json(),
            "clipped" to record.clipped.json(),
            "breed" to record.breed.json(),
            "line" to record.line.json(),
            "origin" to record.origin.json(),
            "status" to record.status.json(),
            "statusDate" to record.statusDate.json(),
            "motherId" to record.motherId.json(),
            "motherText" to record.motherText.json(),
            "father" to record.father.json(),
            "fatherQueenId" to record.fatherQueenId.json(),
            "fatherText" to record.fatherText.json(),
            "mating" to record.mating.json(),
            "matingPlace" to record.matingPlace.json(),
            "matingDate" to record.matingDate.json(),
            "notes" to record.notes.json(),
        )
        is QueenAssignment -> listOf(
            "colonyId" to record.colonyId.json(),
            "queenId" to record.queenId.json(),
            "from" to record.from.json(),
            "to" to record.to.json(),
        )
        // Format 15 (BT-09, BT-10): the Varroa tests, in the beekeeping file.
        is NeedleTest -> listOf(
            "colonyId" to record.colonyId.json(),
            "date" to record.date.json(),
            "cellsTested" to JsonPrimitive(record.cellsTested),
            "cellsCleared" to JsonPrimitive(record.cellsCleared),
        )
        is SugarTest -> listOf(
            "colonyId" to record.colonyId.json(),
            "date" to record.date.json(),
            "grossWeightTenths" to JsonPrimitive(record.grossWeightTenths),
            "emptyWeightTenths" to JsonPrimitive(record.emptyWeightTenths),
            "mites" to JsonPrimitive(record.mites),
        )
        // Format 17 (BT-06): the yearly breeding assessment, in the beekeeping file.
        is BreedingAssessment -> listOf(
            "colonyId" to record.colonyId.json(),
            "year" to JsonPrimitive(record.year),
            "springDevelopment" to JsonPrimitive(record.springDevelopment?.halves),
            "earlyFlowStrength" to JsonPrimitive(record.earlyFlowStrength?.halves),
            "winteringIn" to JsonPrimitive(record.winteringIn),
            "winteringOut" to JsonPrimitive(record.winteringOut),
        )
        // Format 18 (KO-01): the Körung result of a queen, in the beekeeping file.
        is KoerungResult -> listOf(
            "queenId" to record.queenId.json(),
            "date" to record.date.json(),
            "kind" to record.kind.code.json(),
            "workers" to JsonPrimitive(record.workers),
            "drones" to JsonPrimitive(record.drones),
            "cubitalIndexHundredths" to JsonPrimitive(record.cubitalIndexHundredths),
            "hantelIndexHundredths" to JsonPrimitive(record.hantelIndexHundredths),
            "discoidalShiftHundredths" to JsonPrimitive(record.discoidalShiftHundredths),
            "counts" to JsonObject(record.counts.entries.sortedBy { it.key.code }.associate { it.key.code to JsonPrimitive(it.value) }),
        )
        // Format 22 (CB-02): combs and boxes given and taken at a colony, in the beekeeping file.
        is CombChange -> listOf(
            "colonyId" to record.colonyId.json(),
            "hiveId" to record.hiveId.json(),
            "date" to record.date.json(),
        ) + record.changes.json() + listOf(
            "droneBroodCut" to JsonPrimitive(record.droneBroodCut),
            "personId" to record.personId.json(),
            "notes" to record.notes.json(),
        )
        // Format 27 (CA-01): an event of the operation, in the beekeeping file.
        is CalendarEvent -> listOf(
            "title" to record.title.json(),
            "startDate" to record.startDate.json(),
            "endDate" to record.endDate.json(),
            "startTime" to record.startTime?.toString().json(),
            "apiaryId" to record.apiaryId.json(),
            "colonyId" to record.colonyId.json(),
            "notes" to record.notes.json(),
        )
        // Format 26 (FD-04): feed given to a colony, in the beekeeping file.
        is Feeding -> listOf(
            "colonyId" to record.colonyId.json(),
            "hiveId" to record.hiveId.json(),
            "date" to record.date.json(),
            "feed" to record.feed.json(),
            "unit" to record.unit.json(),
            "product" to record.product.json(),
            "amountMilli" to record.amountMilli.json(),
            "personId" to record.personId.json(),
            "notes" to record.notes.json(),
        )
        // Format 20 (CF-09): how a colony was formed, in the beekeeping file.
        is ColonyFormation -> listOf(
            "colonyId" to record.colonyId.json(),
            "kind" to record.kind.code.json(),
            "date" to record.date.json(),
            "motherColonyId" to record.motherColonyId.json(),
            "broodFrames" to JsonPrimitive(record.broodFrames),
            "foodFrames" to JsonPrimitive(record.foodFrames),
            "queenGiven" to record.queenGiven.code.json(),
            "queenId" to record.queenId.json(),
            "source" to record.source.json(),
            "notes" to record.notes.json(),
        )
        is StockBooking -> listOf(
            "itemId" to record.itemId.json(),
            "date" to record.date.json(),
            "quantityMilli" to JsonPrimitive(record.quantityMilli),
            "reason" to record.reason.code.json(),
            "notes" to record.notes.json(),
        )
        // Format 13 (BU-11): the records of the business file.
        is BookingSubcategory -> listOf("category" to record.category.code.json(), "name" to record.name.json())
        is Booking -> listOf(
            "type" to record.type.code.json(),
            "date" to record.date.json(),
            "category" to record.category.code.json(),
            "subcategoryId" to record.subcategoryId.json(),
            "amountCents" to JsonPrimitive(record.amountCents),
            "vatPermille" to record.vatPermille.json(),
            "description" to record.description.json(),
            "stockBookingId" to record.stockBookingId.json(),
            "notes" to record.notes.json(),
        )
        is Product -> listOf(
            "name" to record.name.json(),
            "honeyType" to record.honeyType.json(),
            "jarGrams" to record.jarGrams.json(),
            "consumerPriceCents" to JsonPrimitive(record.consumerPriceCents),
            "retailerPriceCents" to record.retailerPriceCents.json(),
            "active" to JsonPrimitive(record.active),
        )
        is Customer -> listOf(
            "name" to record.name.json(),
            "retailer" to JsonPrimitive(record.retailer),
            "phone" to record.phone.json(),
            "address" to record.address.json(),
            "notes" to record.notes.json(),
            "active" to JsonPrimitive(record.active),
        )
        is Sale -> listOf("date" to record.date.json(), "customerId" to record.customerId.json(), "notes" to record.notes.json())
        is SaleLine -> listOf(
            "saleId" to record.saleId.json(),
            "productId" to record.productId.json(),
            "batchId" to record.batchId.json(),
            "jarGrams" to record.jarGrams.json(),
            "jars" to record.jars.json(),
            "grams" to record.grams.json(),
            "unitPriceCents" to JsonPrimitive(record.unitPriceCents),
            "vatPermille" to record.vatPermille.json(),
        )
        is HoneyCorrection -> listOf(
            "batchId" to record.batchId.json(),
            "date" to record.date.json(),
            "jarGrams" to record.jarGrams.json(),
            "jars" to record.jars.json(),
            "grams" to record.grams.json(),
            "reason" to record.reason.code.json(),
            "notes" to record.notes.json(),
        )
        is HarvestCleaning -> listOf(
            "date" to record.date.json(),
            "cleaned" to CleaningItem.join(record.cleaned).json(),
            "checked" to CleaningCheck.join(record.checked).json(),
            "agent" to record.agent.json(),
            "personId" to record.personId.json(),
            "notes" to record.notes.json(),
        )
        // Format 6 (HV-26): a container of honey.
        is HarvestContainer -> listOf("name" to record.name.json(), "typeId" to record.typeId.json())
        // Format 7 (HV-28): a kind of container.
        is ContainerType -> listOf("name" to record.name.json(), "prefix" to record.prefix.json()) + record.labelSize.json()
        // Format 9 (AT-04): a photo or a receipt; the file is next to the sync file.
        is Attachment -> listOf(
            "inspectionId" to record.inspectionId.json(),
            "purchaseId" to record.purchaseId.json(),
            "analysisId" to record.analysisId.json(),
            "bookingId" to record.bookingId.json(),
            "koerungId" to record.koerungId.json(),
            "kind" to record.kind.code.json(),
            "hash" to record.hash.json(),
            "mimeType" to record.mimeType.json(),
            "sizeBytes" to JsonPrimitive(record.sizeBytes),
            "fileName" to record.fileName.json(),
            "position" to JsonPrimitive(record.position),
        )
        // Format 9 (TR-01): a purchase of a medicine.
        is MedicinePurchase -> listOf(
            "product" to record.product.json(),
            "activeIngredient" to record.activeIngredient.json(),
            "batchNumber" to record.batchNumber.json(),
            "purchasedOn" to record.purchasedOn.json(),
            "supplier" to record.supplier.json(),
            "quantity" to record.quantity.json(),
            "notes" to record.notes.json(),
        )
        // Format 10 (VL-01, TT-01, VL-02).
        is Vehicle -> listOf(
            "name" to record.name.json(),
            "plate" to record.plate.json(),
            "active" to JsonPrimitive(record.active),
        )
        is TimeEntry -> listOf(
            "personId" to record.personId.json(),
            "date" to record.date.json(),
            "durationMinutes" to JsonPrimitive(record.durationMinutes),
            "activity" to record.activity.code.json(),
            "apiaryId" to record.apiaryId.json(),
            "colonyId" to record.colonyId.json(),
            "notes" to record.notes.json(),
            "createdBy" to record.createdBy.json(),
        )
        is Trip -> listOf(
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
        )
        is HarvestEntry -> listOf(
            "batchId" to record.batchId.json(),
            "colonyId" to record.colonyId.json(),
            "amountGrams" to JsonPrimitive(record.amount.value),
        )
        is Person -> listOf(
            "name" to record.name.json(),
            "active" to JsonPrimitive(record.active),
        )
        is Task -> listOf(
            "colonyId" to record.colonyId.json(),
            "apiaryId" to record.apiaryId.json(),
            "dueDate" to record.dueDate.json(),
            "title" to record.title.json(),
            "personId" to record.personId.json(),
            "notes" to record.notes.json(),
            "doneAt" to record.doneAt.json(),
            "containerId" to record.containerId.json(),
        )
        is OwnHiveType -> listOf(
            "name" to record.name.json(),
            "colour" to record.colour.json(),
            "removalAllowed" to JsonPrimitive(record.removalAllowed),
            "combWeightGrams" to record.combWeight?.value.json(),
            // Format 7 (HT-13, HT-14).
            "prefix" to record.prefix.json(),
        ) + record.labelSize.json()
        // Format 6 (HV-12): honey taken from a colony before the extraction.
        is HarvestRemoval -> listOf(
            "colonyId" to record.colonyId.json(),
            "date" to record.date.json(),
            "combs" to record.combs.json(),
            "amountGrams" to record.amount?.value.json(),
            "amountEntered" to JsonPrimitive(record.amountEntered),
            "honeyType" to record.honeyType.json(),
            "personId" to record.personId.json(),
            "extractionId" to record.extractionId.json(),
        )
        // Format 6 (HV-22): one run of extracting combs.
        is HarvestExtraction -> listOf(
            "batchId" to record.batchId.json(),
            "date" to record.date.json(),
            "personId" to record.personId.json(),
            "amountGrams" to JsonPrimitive(record.amount.value),
            "waterMilli" to record.waterMilli.json(),
        )
        // Format 6 (HT-11): a null field keeps the default of the type.
        is HiveTypeSetting -> listOf(
            "code" to record.code.json(),
            "name" to record.name.json(),
            "colour" to record.colour.json(),
            "removalAllowed" to record.removalAllowed.json(),
            "combWeightGrams" to record.combWeight?.value.json(),
            // Format 7 (HT-13, HT-14).
            "prefix" to record.prefix.json(),
        ) + record.labelSize.json()
        // Format 5 (TP-01): every field of every kind; fields of another kind are null.
        is Template -> {
            val treatment = record.content as? TemplateContent.Treatment
            val task = record.content as? TemplateContent.Task
            val inspection = record.content as? TemplateContent.Inspection
            val feeding = record.content as? TemplateContent.Feeding
            listOf(
                "kind" to record.kind.json(),
                "name" to record.name.json(),
                "position" to JsonPrimitive(record.position),
                "quickAction" to JsonPrimitive(record.quickAction),
                "product" to (treatment?.product ?: feeding?.product).json(),
                "dose" to treatment?.dose.json(),
                "lengthDays" to JsonPrimitive(treatment?.lengthDays),
                "withdrawalDays" to JsonPrimitive(treatment?.withdrawalDays),
                "title" to task?.title.json(),
                "dueInDays" to JsonPrimitive(task?.dueInDays),
                "personId" to task?.personId.json(),
                "strength" to JsonPrimitive(inspection?.strength?.value),
                "broodFrames" to JsonPrimitive(inspection?.broodFrames),
                "eggsSeen" to JsonPrimitive(inspection?.eggsSeen),
                "openBroodSeen" to JsonPrimitive(inspection?.openBroodSeen),
                "cappedBroodSeen" to JsonPrimitive(inspection?.cappedBroodSeen),
                "queenSeen" to JsonPrimitive(inspection?.queenSeen),
                "queenCells" to inspection?.queenCells.json(),
                "queenlessSuspected" to JsonPrimitive(inspection?.queenlessSuspected),
                "foodStores" to JsonPrimitive(inspection?.foodStores?.value),
                "notes" to record.content.notes.json(),
                "gentleness" to JsonPrimitive(inspection?.gentleness?.halves),
                "calmness" to JsonPrimitive(inspection?.calmness?.halves),
                "swarmTendency" to JsonPrimitive(inspection?.swarmTendency?.halves),
                // Format 26 (FD-12)
                "feed" to feeding?.feed.json(),
                "unit" to feeding?.unit.json(),
                "amountMilli" to JsonPrimitive(feeding?.amountMilli),
            )
        }
    }

    private fun decodeItem(kind: RecordKind, o: JsonObject): SyncItem {
        val meta = RecordMeta(
            id = o.uuid("id"),
            version = o.int("version"),
            updatedAt = o.instant("updatedAt"),
            updatedBy = o.uuid("updatedBy"),
            deletedAt = o.instantOrNull("deletedAt"),
        )
        if (meta.isDeleted) return SyncItem.Tombstone(kind, meta)
        val record = when (kind) {
            RecordKind.APIARY -> Apiary(
                meta, o.string("name"), o.stringOrNull("locationText"), o.doubleOrNull("latitude"),
                o.doubleOrNull("longitude"), o.stringOrNull("notes"), o.uuidOrNull("contactId"),
            )
            RecordKind.HIVE -> Hive(
                meta, HiveNumber(o.string("number")), o.stringOrNull("name"), apiaryId = null,
                status = o.code("status", HiveStatus::fromCode), notes = o.stringOrNull("notes"),
                type = o.codeOrNull("type", HiveType::fromCode), ownTypeId = o.uuidOrNull("ownTypeId"),
            )
            RecordKind.HIVE_STAY -> HiveStay(meta, o.uuid("hiveId"), o.uuid("apiaryId"), o.date("from"), o.dateOrNull("to"))
            RecordKind.COLONY -> Colony(
                meta, o.stringOrNull("name"), o.codeOrNull("origin", ColonyOrigin::fromCode), o.stringOrNull("originNotes"),
                o.code("status", ColonyStatus::fromCode), o.intOrNull("inspectionIntervalDays"), o.stringOrNull("notes"),
                o.codeOrNull("breedingExclusion", BreedingExclusion::fromCode), o.dateOrNull("inspectionSkippedOn"),
            )
            RecordKind.COLONY_PLACEMENT -> ColonyPlacement(
                meta, o.uuid("colonyId"), o.uuid("hiveId"), o.date("from"), o.dateOrNull("to"),
            )
            RecordKind.INSPECTION -> Inspection(
                meta, o.uuid("colonyId"), o.uuidOrNull("hiveId"), o.date("date"), o.intOrNull("strength")?.let(::Scale1to5),
                o.intOrNull("broodFrames"), o.booleanOrNull("eggsSeen"), o.booleanOrNull("openBroodSeen"),
                o.booleanOrNull("cappedBroodSeen"), o.booleanOrNull("queenSeen"), o.codeOrNull("queenCells", QueenCells::fromCode),
                o.booleanOrNull("queenlessSuspected"), o.intOrNull("foodStores")?.let(::Scale1to5), o.stringOrNull("notes"),
                o.uuidOrNull("personId"), o.intOrNull("gentleness")?.let(::TraitScore), o.intOrNull("calmness")?.let(::TraitScore),
                o.intOrNull("swarmTendency")?.let(::TraitScore),
            )
            RecordKind.TREATMENT -> Treatment(
                meta, o.uuid("colonyId"), o.date("date"), o.dateOrNull("endDate"), o.string("product"),
                o.stringOrNull("dose"), o.int("withdrawalDays"), o.stringOrNull("notes"), o.uuidOrNull("personId"),
                o.uuidOrNull("purchaseId"),
            )
            RecordKind.HARVEST_BATCH -> HarvestBatch(
                meta, o.string("code"), o.date("date"), o.stringOrNull("extractorName"), o.stringOrNull("honeyType"),
                o.stringOrNull("notes"), o.uuidOrNull("containerId"), o.dateOrNull("emptiedOn"),
                o.codeOrNull("qualityClass", QualityClass::fromCode), o.boolean("qualityMark"),
            )
            RecordKind.HARVEST_ANALYSIS -> HarvestAnalysis(
                meta, o.uuid("batchId"), o.date("date"), o.stringOrNull("lab"), o.intOrNull("waterMilli"), o.intOrNull("hmfMilli"),
                o.intOrNull("diastaseMilli"), o.intOrNull("sugarSumMilli"), o.intOrNull("sucroseMilli"), o.intOrNull("insolubleMilli"),
                o.intOrNull("freeAcidsMilli"), o.intOrNull("conductivityMilli"), o.stringOrNull("notes"),
            )
            RecordKind.HARVEST_FILLING -> HarvestFilling(
                meta, o.uuid("batchId"), o.date("date"), o.int("jars"), o.intOrNull("labelFrom"), o.intOrNull("labelTo"),
                o.intOrNull("jarGrams"), o.stringOrNull("notes"), o.uuidOrNull("jarItemId"), o.uuidOrNull("lidItemId"), o.uuidOrNull("labelItemId"),
            )
            RecordKind.HARVEST_LIQUEFACTION -> HarvestLiquefaction(
                meta, o.uuid("batchId"), o.date("date"), o.int("honeyCelsius"), o.stringOrNull("device"), o.intOrNull("deviceCelsius"),
                o.stringOrNull("notes"),
            )
            RecordKind.CONTACT -> Contact(meta, o.string("name"), o.string("phone"), o.stringOrNull("notes"))
            RecordKind.STOCK_ITEM -> StockItem(
                meta, o.string("name"), o.code("kind", StockKind::fromCode), o.code("unit", StockUnit::fromCode), o.intOrNull("minimumMilli"),
                o.stringOrNull("place"), o.boolean("active"), o.stringOrNull("notes"),
            )
            RecordKind.QUEEN -> Queen(
                meta, o.stringOrNull("studbookNumber"), o.intOrNull("year"), o.booleanOrNull("marked"), o.booleanOrNull("clipped"),
                o.codeOrNull("breed", QueenBreed::fromCode), o.stringOrNull("line"), o.codeOrNull("origin", QueenOrigin::fromCode),
                o.code("status", QueenStatus::fromCode), o.dateOrNull("statusDate"), o.uuidOrNull("motherId"), o.stringOrNull("motherText"),
                o.codeOrNull("father", QueenFather::fromCode), o.uuidOrNull("fatherQueenId"), o.stringOrNull("fatherText"),
                o.codeOrNull("mating", QueenMating::fromCode), o.stringOrNull("matingPlace"), o.dateOrNull("matingDate"), o.stringOrNull("notes"),
            )
            RecordKind.QUEEN_ASSIGNMENT -> QueenAssignment(meta, o.uuid("colonyId"), o.uuid("queenId"), o.date("from"), o.dateOrNull("to"))
            RecordKind.NEEDLE_TEST -> NeedleTest(meta, o.uuid("colonyId"), o.date("date"), o.int("cellsTested"), o.int("cellsCleared"))
            RecordKind.SUGAR_TEST -> SugarTest(
                meta, o.uuid("colonyId"), o.date("date"), o.int("grossWeightTenths"), o.int("emptyWeightTenths"), o.int("mites"),
            )
            RecordKind.BREEDING_ASSESSMENT -> BreedingAssessment(
                meta, o.uuid("colonyId"), o.int("year"), o.intOrNull("springDevelopment")?.let(::TraitScore),
                o.intOrNull("earlyFlowStrength")?.let(::TraitScore), o.intOrNull("winteringIn"), o.intOrNull("winteringOut"),
            )
            RecordKind.KOERUNG_RESULT -> KoerungResult(
                meta, o.uuid("queenId"), o.date("date"), o.code("kind", KoerungKind::fromCode), o.intOrNull("workers"),
                o.intOrNull("drones"), o.intOrNull("cubitalIndexHundredths"), o.intOrNull("hantelIndexHundredths"), o.intOrNull("discoidalShiftHundredths"),
                (o["counts"] as? JsonObject).orEmpty().entries.mapNotNull { (code, value) -> KoerungCount.fromCode(code)?.let { it to (value as JsonPrimitive).int } }.toMap(),
            )
            RecordKind.CALENDAR_EVENT -> CalendarEvent(
                meta, o.string("title"), o.date("startDate"), o.dateOrNull("endDate"), o.stringOrNull("startTime")?.let(LocalTime::parse),
                o.uuidOrNull("apiaryId"), o.uuidOrNull("colonyId"), o.stringOrNull("notes"),
            )
            RecordKind.FEEDING -> Feeding(
                meta, o.uuid("colonyId"), o.uuidOrNull("hiveId"), o.date("date"), o.code("feed", FeedKind::fromCode),
                o.code("unit", FeedUnit::fromCode), o.stringOrNull("product"), o.intOrNull("amountMilli"), o.uuidOrNull("personId"),
                o.stringOrNull("notes"),
            )
            RecordKind.COMB_CHANGE -> CombChange(
                meta, o.uuid("colonyId"), o.uuidOrNull("hiveId"), o.date("date"), o.combChanges(), o.boolean("droneBroodCut"),
                o.uuidOrNull("personId"), o.stringOrNull("notes"),
            )
            RecordKind.COLONY_FORMATION -> ColonyFormation(
                meta, o.uuid("colonyId"), o.code("kind", FormationKind::fromCode), o.date("date"), o.uuidOrNull("motherColonyId"),
                o.intOrNull("broodFrames"), o.intOrNull("foodFrames"), o.code("queenGiven", QueenGiven::fromCode), o.uuidOrNull("queenId"),
                o.stringOrNull("source"), o.stringOrNull("notes"),
            )
            RecordKind.STOCK_BOOKING -> StockBooking(
                meta, o.uuid("itemId"), o.date("date"), o.int("quantityMilli"), o.code("reason", StockReason::fromCode), o.stringOrNull("notes"),
            )
            RecordKind.BOOKING_SUBCATEGORY -> BookingSubcategory(meta, o.code("category", BookingCategory::fromCode), o.string("name"))
            RecordKind.BOOKING -> Booking(
                meta, o.code("type", BookingType::fromCode), o.date("date"), o.code("category", BookingCategory::fromCode), o.uuidOrNull("subcategoryId"),
                o.int("amountCents"), o.intOrNull("vatPermille"), o.stringOrNull("description"), o.uuidOrNull("stockBookingId"), o.stringOrNull("notes"),
            )
            RecordKind.PRODUCT -> Product(
                meta, o.string("name"), o.stringOrNull("honeyType"), o.intOrNull("jarGrams"), o.int("consumerPriceCents"),
                o.intOrNull("retailerPriceCents"), o.boolean("active"),
            )
            RecordKind.CUSTOMER -> Customer(
                meta, o.string("name"), o.boolean("retailer"), o.stringOrNull("phone"), o.stringOrNull("address"), o.stringOrNull("notes"),
                o.boolean("active"),
            )
            RecordKind.SALE -> Sale(meta, o.date("date"), o.uuidOrNull("customerId"), o.stringOrNull("notes"))
            RecordKind.SALE_LINE -> SaleLine(
                meta, o.uuid("saleId"), o.uuid("productId"), o.uuid("batchId"), o.intOrNull("jarGrams"), o.intOrNull("jars"), o.intOrNull("grams"),
                o.int("unitPriceCents"), o.intOrNull("vatPermille"),
            )
            RecordKind.HONEY_CORRECTION -> HoneyCorrection(
                meta, o.uuid("batchId"), o.date("date"), o.intOrNull("jarGrams"), o.intOrNull("jars"), o.intOrNull("grams"),
                o.code("reason", HoneyCorrectionReason::fromCode), o.stringOrNull("notes"),
            )
            RecordKind.HARVEST_CLEANING -> HarvestCleaning(
                meta, o.date("date"), CleaningItem.parse(o.string("cleaned")), CleaningCheck.parse(o.string("checked")), o.stringOrNull("agent"),
                o.uuidOrNull("personId"), o.stringOrNull("notes"),
            )
            RecordKind.HARVEST_CONTAINER -> HarvestContainer(meta, o.string("name"), o.uuidOrNull("typeId"))
            RecordKind.CONTAINER_TYPE -> ContainerType(meta, o.string("name"), o.string("prefix"), o.labelSize())
            RecordKind.ATTACHMENT -> Attachment(
                meta, o.uuidOrNull("inspectionId"), o.uuidOrNull("purchaseId"), o.code("kind", AttachmentKind::fromCode), o.string("hash"),
                o.string("mimeType"), o.int("sizeBytes"), o.stringOrNull("fileName"), o.int("position"), o.uuidOrNull("analysisId"),
                o.uuidOrNull("bookingId"), o.uuidOrNull("koerungId"),
            )
            RecordKind.MEDICINE_PURCHASE -> MedicinePurchase(
                meta, o.string("product"), o.stringOrNull("activeIngredient"), o.stringOrNull("batchNumber"), o.date("purchasedOn"),
                o.stringOrNull("supplier"), o.stringOrNull("quantity"), o.stringOrNull("notes"),
            )
            RecordKind.VEHICLE -> Vehicle(meta, o.string("name"), o.stringOrNull("plate"), o.boolean("active"))
            RecordKind.TIME_ENTRY -> TimeEntry(
                meta, o.uuid("personId"), o.date("date"), o.int("durationMinutes"), o.code("activity", ActivityType::fromCode),
                o.uuidOrNull("apiaryId"), o.uuidOrNull("colonyId"), o.stringOrNull("notes"), o.uuidOrNull("createdBy"),
            )
            RecordKind.TRIP -> Trip(
                meta, o.uuid("personId"), o.uuid("vehicleId"), o.date("date"), o.int("distanceKm"), o.intOrNull("startKm"), o.intOrNull("endKm"),
                o.uuidOrNull("fromApiaryId"), o.stringOrNull("fromText"), o.uuidOrNull("toApiaryId"), o.stringOrNull("toText"), o.stringOrNull("purpose"), o.uuidOrNull("createdBy"),
            )
            RecordKind.HARVEST_ENTRY -> HarvestEntry(meta, o.uuid("batchId"), o.uuidOrNull("colonyId"), Grams(o.int("amountGrams")))
            RecordKind.PERSON -> Person(meta, o.string("name"), o.boolean("active"))
            RecordKind.TASK -> Task(
                meta, o.uuidOrNull("colonyId"), o.date("dueDate"), o.string("title"), o.stringOrNull("notes"),
                o.instantOrNull("doneAt"), o.uuidOrNull("apiaryId"), o.uuidOrNull("personId"), o.uuidOrNull("containerId"),
            )
            RecordKind.OWN_HIVE_TYPE -> OwnHiveType(
                meta, o.string("name"), o.code("colour", LabelColour::fromCode), o.boolean("removalAllowed"), o.intOrNull("combWeightGrams")?.let(::Grams),
                o.string("prefix"), o.labelSize(),
            )
            RecordKind.HARVEST_REMOVAL -> HarvestRemoval(
                meta, o.uuid("colonyId"), o.date("date"), o.intOrNull("combs"), o.intOrNull("amountGrams")?.let(::Grams),
                o.boolean("amountEntered"), o.stringOrNull("honeyType"), o.uuidOrNull("personId"), o.uuidOrNull("extractionId"),
            )
            RecordKind.HARVEST_EXTRACTION -> HarvestExtraction(
                meta, o.uuid("batchId"), o.date("date"), o.uuidOrNull("personId"), Grams(o.int("amountGrams")), o.intOrNull("waterMilli"),
            )
            RecordKind.HIVE_TYPE_SETTING -> HiveTypeSetting(
                meta, o.code("code", HiveType::fromCode), o.stringOrNull("name"), o.codeOrNull("colour", LabelColour::fromCode),
                o.booleanOrNull("removalAllowed"), o.intOrNull("combWeightGrams")?.let(::Grams), o.stringOrNull("prefix"), o.labelSize(),
            )
            RecordKind.TEMPLATE -> Template(
                meta, o.string("name"), o.int("position"), o.boolean("quickAction"),
                when (o.code("kind", TemplateKind::fromCode)) {
                    TemplateKind.TREATMENT -> TemplateContent.Treatment(
                        o.string("product"), o.stringOrNull("dose"), o.intOrNull("lengthDays"), o.intOrNull("withdrawalDays"),
                        o.stringOrNull("notes"),
                    )
                    TemplateKind.TASK -> TemplateContent.Task(o.string("title"), o.int("dueInDays"), o.uuidOrNull("personId"), o.stringOrNull("notes"))
                    TemplateKind.INSPECTION -> TemplateContent.Inspection(
                        o.intOrNull("strength")?.let(::Scale1to5), o.intOrNull("broodFrames"), o.booleanOrNull("eggsSeen"),
                        o.booleanOrNull("openBroodSeen"), o.booleanOrNull("cappedBroodSeen"), o.booleanOrNull("queenSeen"),
                        o.codeOrNull("queenCells", QueenCells::fromCode), o.booleanOrNull("queenlessSuspected"),
                        o.intOrNull("foodStores")?.let(::Scale1to5), o.stringOrNull("notes"),
                        o.intOrNull("gentleness")?.let(::TraitScore), o.intOrNull("calmness")?.let(::TraitScore),
                        o.intOrNull("swarmTendency")?.let(::TraitScore),
                    )
                    TemplateKind.FEEDING -> TemplateContent.Feeding(
                        o.code("feed", FeedKind::fromCode), o.codeOrNull("unit", FeedUnit::fromCode), o.stringOrNull("product"),
                        o.intOrNull("amountMilli"), o.stringOrNull("notes"),
                    )
                },
            )
        }
        return SyncItem.Live(record)
    }

    // --- Values. Every key must be present; null only where the field is optional. ---

    private fun String?.json(): JsonElement = this?.let(::JsonPrimitive) ?: JsonNull

    /** Format 7 (HT-13): a label size as two fields, both null for none. */
    private fun LabelSize?.json(): List<Pair<String, JsonElement>> =
        listOf("labelWidthMm" to this?.widthMm.json(), "labelHeightMm" to this?.heightMm.json())

    private fun JsonObject.labelSize(): LabelSize? {
        val width = intOrNull("labelWidthMm") ?: return null
        return intOrNull("labelHeightMm")?.let { LabelSize(width, it) }
    }
    private fun UUID?.json(): JsonElement = this?.toString().json()
    private fun Instant?.json(): JsonElement = this?.let(instantFormat::format).json()
    private fun LocalDate?.json(): JsonElement = this?.toString().json()
    private fun StableCode?.json(): JsonElement = this?.code.json()
    private fun Int?.json(): JsonElement = this?.let(::JsonPrimitive) ?: JsonNull
    private fun Boolean?.json(): JsonElement = this?.let(::JsonPrimitive) ?: JsonNull

    /** The value of [key], or null for JSON null. A missing key is an error. */
    private fun JsonObject.primitiveOrNull(key: String): JsonPrimitive? {
        val element = getValue(key)
        return if (element is JsonNull) null else element as JsonPrimitive
    }

    private fun JsonObject.stringOrNull(key: String): String? =
        primitiveOrNull(key)?.also { require(it.isString) { "$key must be a string" } }?.content

    private fun JsonObject.string(key: String): String = requireNotNull(stringOrNull(key)) { "$key is missing" }

    private fun JsonObject.numberOrNull(key: String): JsonPrimitive? =
        primitiveOrNull(key)?.also { require(!it.isString) { "$key must not be a string" } }

    private fun JsonObject.intOrNull(key: String): Int? = numberOrNull(key)?.int
    private fun JsonObject.int(key: String): Int = requireNotNull(intOrNull(key)) { "$key is missing" }
    private fun JsonObject.doubleOrNull(key: String): Double? = numberOrNull(key)?.double
    private fun JsonObject.booleanOrNull(key: String): Boolean? = numberOrNull(key)?.boolean
    private fun JsonObject.boolean(key: String): Boolean = requireNotNull(booleanOrNull(key)) { "$key is missing" }
    private fun JsonObject.uuidOrNull(key: String): UUID? = stringOrNull(key)?.let(UUID::fromString)
    private fun JsonObject.uuid(key: String): UUID = UUID.fromString(string(key))
    private fun JsonObject.instantOrNull(key: String): Instant? = stringOrNull(key)?.let(Instant::parse)
    private fun JsonObject.instant(key: String): Instant = Instant.parse(string(key))
    private fun JsonObject.dateOrNull(key: String): LocalDate? = stringOrNull(key)?.let(LocalDate::parse)
    private fun JsonObject.date(key: String): LocalDate = LocalDate.parse(string(key))

    private fun <E> JsonObject.codeOrNull(key: String, fromCode: (String) -> E?): E? =
        stringOrNull(key)?.let { requireNotNull(fromCode(it)) { "Unknown code '$it' in $key" } }

    private fun <E> JsonObject.code(key: String, fromCode: (String) -> E?): E =
        requireNotNull(codeOrNull(key, fromCode)) { "$key is missing" }
}
