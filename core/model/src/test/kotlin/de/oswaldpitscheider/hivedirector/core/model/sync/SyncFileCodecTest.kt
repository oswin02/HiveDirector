package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveStays
import java.time.LocalDate
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.TemplateContent
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypePrefixes
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.AT
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.file
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Sync format, "Tests – File".
class SyncFileCodecTest {

    private fun example(version: Int): String =
        checkNotNull(javaClass.getResource("/sync/format-v$version.json")).readText()

    private fun json(text: String): JsonObject = Json.parseToJsonElement(text).jsonObject

    @Test
    fun `writing and reading again gives the same data`() {
        assertEquals(SyncDecodeResult.Ok(file), SyncFileCodec.decode(SyncFileCodec.encode(file)))
    }

    @Test
    fun `the same data gives byte-identical output, whatever the order of records and devices`() {
        val shuffled = file.copy(items = file.items.reversed(), devices = file.devices.entries.reversed().associate { it.toPair() })

        assertEquals(SyncFileCodec.encode(file), SyncFileCodec.encode(shuffled))
    }

    @Test
    fun `LO-03 the file is compact JSON of the current format version, sorted by id, and missing values are null`() {
        val text = SyncFileCodec.encode(file)
        val apiary = json(text)["apiaries"]!!.jsonArray.single().jsonObject

        assertTrue(text.startsWith("{\"format\":\"hivedirector-sync\",\"formatVersion\":29,\"area\":\"bees\",\"writtenAt\":"), text.take(80))
        assertFalse(text.trimEnd().contains('\n'))
        assertEquals("null", apiary["notes"].toString())
        assertEquals(
            listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "name", "locationText", "latitude", "longitude", "notes", "contactId"),
            apiary.keys.toList(),
        )
        assertEquals("\"2026-10-19T16:02:11.123Z\"", apiary["updatedAt"].toString())
    }

    @Test
    fun `LO-03 a file of format version 1 is not read`() {
        assertEquals(SyncDecodeResult.Damaged("format version 1 is no longer read"), SyncFileCodec.decode(example(1)))
    }

    @Test
    fun `the current format writes exactly the example file`() {
        assertEquals(example(SyncFileCodec.FORMAT_VERSION), SyncFileCodec.encode(file))
    }

    @Test
    fun `ER-03 a damaged file says why, without content of records (ER-02)`() {
        fun reason(text: String) = (SyncFileCodec.decode(text) as SyncDecodeResult.Damaged).reason

        assertEquals("no JSON object", reason("{ \"colonies\": [\"Linde\""))
        assertEquals("not a HiveDirector file", reason("""{"format": "other", "formatVersion": 1}"""))
        assertEquals("no format version", reason("""{"format": "hivedirector-sync"}"""))
        assertEquals("records unreadable (java.lang.IllegalArgumentException)", reason(example(2).replace("\"V-2026-014\"", "42")))
    }

    @Test
    fun `SY-07 broken JSON and an unknown format are rejected as damaged`() {
        listOf(
            "{ not json",
            """{"format": "other", "formatVersion": 1}""",
            "[]",
            example(2).replace("\"V-2026-014\"", "42"),
        ).forEach { assertInstanceOf(SyncDecodeResult.Damaged::class.java, SyncFileCodec.decode(it), it) }
    }

    @Test
    fun `SY-08 a newer format version is rejected`() {
        val newer = example(1).replace("\"formatVersion\": 1", "\"formatVersion\": 99")

        assertEquals(SyncDecodeResult.TooNew(99), SyncFileCodec.decode(newer))
    }

    @Test
    fun `tombstones keep only the common fields`() {
        val deleted = SyncFixtures.hive.copy(meta = SyncFixtures.hive.meta.delete(AT, SyncFixtures.DEVICE_A))
        val text = SyncFileCodec.encode(file.copy(items = listOf(SyncItem.Live(deleted))))
        val hive = json(text)["hives"]!!.jsonArray.single().jsonObject

        assertEquals(listOf("id", "version", "updatedAt", "updatedBy", "deletedAt"), hive.keys.toList())
        val read = (SyncFileCodec.decode(text) as SyncDecodeResult.Ok).file.items.single()
        assertEquals(SyncItem.Tombstone(RecordKind.HIVE, deleted.meta), read)
    }

    @Test
    fun `SY-14 the file holds only the synced records and the device list, no device-local settings`() {
        assertEquals(
            listOf(
                "format", "formatVersion", "area", "writtenAt", "writtenBy", "devices", "yearFiles", "apiaries", "hives", "colonies",
                "colonyPlacements", "hiveStays", "inspections", "treatments", "harvestBatches", "harvestEntries", "persons", "tasks", "calendarEvents",
                "matingStations", "rearingSeries", "rearingCells",
                "ownHiveTypes", "templates", "hiveTypeSettings", "harvestRemovals", "harvestExtractions", "harvestContainers", "containerTypes", "attachments", "medicinePurchases", "vehicles", "harvestAnalyses", "harvestFillings", "harvestLiquefactions", "harvestCleanings", "contacts", "stockItems", "stockBookings", "queens", "queenAssignments", "needleTests", "sugarTests", "breedingAssessments", "koerungResults", "colonyFormations", "combChanges", "feedings",
            ),
            json(SyncFileCodec.encode(file)).keys.toList(),
        )
    }

    @Test
    fun `an empty file starts without records and devices`() {
        assertEquals(SyncFile.EMPTY, (SyncFileCodec.decode(SyncFileCodec.encode(SyncFile.EMPTY)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `LO-08 a colony without a name is written as null and read back`() {
        val colony = file.items.filterIsInstance<SyncItem.Live>().map { it.record }.filterIsInstance<de.oswaldpitscheider.hivedirector.core.model.Colony>().first()
        val nameless = file.copy(items = file.items.map { if (it.meta.id == colony.meta.id) SyncItem.Live(colony.copy(name = null)) else it })

        val text = SyncFileCodec.encode(nameless)

        assertTrue(text.contains("\"name\":null"))
        assertEquals(SyncDecodeResult.Ok(nameless), SyncFileCodec.decode(text))
    }

    @Test
    fun `WA-01 WA-03 format 3 holds persons, and tasks with their apiary and person`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals("\"Hans\"", root["persons"]!!.jsonArray.single().jsonObject["name"].toString())
        val tasks = root["tasks"]!!.jsonArray.map { it.jsonObject }
        assertEquals(
            listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "colonyId", "apiaryId", "dueDate", "title", "personId", "notes", "doneAt"),
            tasks.first().keys.toList().dropLast(3),
        )
        assertEquals("\"${SyncFixtures.apiary.meta.id}\"", tasks.single { it["title"].toString() == "\"Durchsicht\"" }["apiaryId"].toString())
    }

    @Test
    fun `WA-03 WA-11 a file of format 2 is read, reminders become tasks, nothing has a person yet, a hive's apiary becomes a stay`() {
        val read = (SyncFileCodec.decode(example(2)) as SyncDecodeResult.Ok).file

        // WA-11: the hive's apiary of format 2 becomes an open stay from the day of the hive's last change.
        val converted = HiveStay(
            SyncFixtures.hive.meta.copy(id = HiveStays.convertedStayId(SyncFixtures.hive.meta.id)),
            SyncFixtures.hive.meta.id, SyncFixtures.apiary.meta.id, LocalDate.of(2026, 10, 19), null,
        )
        val expected = file.items.mapNotNull { item ->
            when (val record = (item as? SyncItem.Live)?.record) {
                is Vehicle, is OwnHiveType, is Template, is HiveTypeSetting, is HarvestRemoval, is HarvestExtraction, is HarvestContainer, is ContainerType -> null
                is Hive -> if (record == SyncFixtures.typedHive) null else SyncItem.Live(record.copy(type = null))
                is HiveStay -> SyncItem.Live(converted)
                is Person -> null
                is Task -> if (record.apiaryId != null) null else SyncItem.Live(record.copy(personId = null))
                is Inspection -> SyncItem.Live(record.copy(personId = null))
                is Treatment -> SyncItem.Live(record.copy(personId = null))
                else -> item
            }
        }
        assertEquals(file.copy(items = expected).withoutLaterRecords(), read)
    }

    @Test
    fun `WA-11 format 3 holds the stays of the hives, and hives no longer have an apiary`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals(
            listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "hiveId", "apiaryId", "from", "to"),
            root["hiveStays"]!!.jsonArray.single().jsonObject.keys.toList(),
        )
        assertFalse(root["hives"]!!.jsonArray.first().jsonObject.containsKey("apiaryId"))
    }

    @Test
    fun `HT-01 HT-04 format 4 holds the own hive types after all other arrays, and hives with their type`() {
        val text = SyncFileCodec.encode(file)
        val root = json(text)

        assertEquals("ownHiveTypes", root.keys.toList()[root.keys.size - 26])
        val warre = root["ownHiveTypes"]!!.jsonArray.single().jsonObject
        assertEquals("\"Warré\"", warre["name"].toString())
        assertEquals("\"OLIVE\"", warre["colour"].toString())
        val hives = root["hives"]!!.jsonArray.map { it.jsonObject }.filter { it.containsKey("number") }
        assertEquals(listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "number", "name", "status", "notes", "type", "ownTypeId"), hives.first().keys.toList())
        assertEquals(listOf("\"DADANT\"", "null"), hives.map { it["type"].toString() })
        assertEquals(listOf("null", "\"${SyncFixtures.ownType.meta.id}\""), hives.map { it["ownTypeId"].toString() })
    }

    @Test
    fun `HT-01 a file of format 3 is read, no hive has a type and there are no own types yet`() {
        val read = (SyncFileCodec.decode(example(3)) as SyncDecodeResult.Ok).file

        val expected = file.items.mapNotNull { item ->
            when (val record = (item as? SyncItem.Live)?.record) {
                is Vehicle, is OwnHiveType, is Template, is HiveTypeSetting, is HarvestRemoval, is HarvestExtraction, is HarvestContainer, is ContainerType -> null
                is Hive -> if (record == SyncFixtures.typedHive) null else SyncItem.Live(record.copy(type = null))
                else -> item
            }
        }
        assertEquals(file.copy(items = expected).withoutLaterRecords(), read)
    }

    @Test
    fun `TP-01 format 5 holds the templates after all other arrays, with every field of the data model`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals("templates", root.keys.toList().dropLast(24).last())
        val templates = root["templates"]!!.jsonArray.map { it.jsonObject }
        assertEquals(
            listOf(
                "id", "version", "updatedAt", "updatedBy", "deletedAt", "kind", "name", "position", "quickAction", "product", "dose",
                "lengthDays", "withdrawalDays", "title", "dueInDays", "personId", "strength", "broodFrames", "eggsSeen", "openBroodSeen",
                "cappedBroodSeen", "queenSeen", "queenCells", "queenlessSuspected", "foodStores", "notes", "gentleness", "calmness", "swarmTendency", "feed", "unit", "amountMilli",
            ),
            templates.first().keys.toList(),
        )
        assertEquals(listOf("\"TREATMENT\"", "\"INSPECTION\"", "\"TASK\"", "\"FEEDING\""), templates.map { it["kind"].toString() })
        // Fields of another kind are empty.
        assertEquals(listOf("\"Oxalsäure\"", "null", "null", "\"Apifonda\""), templates.map { it["product"].toString() })
        assertEquals(listOf("0", "null", "null", "null"), templates.map { it["withdrawalDays"].toString() })
        assertEquals(listOf("null", "null", "7", "null"), templates.map { it["dueInDays"].toString() })
    }

    @Test
    fun `TP-01 a file of format 4 is read, there are no templates yet`() {
        val read = (SyncFileCodec.decode(example(4)) as SyncDecodeResult.Ok).file

        val expected = file.items.filterNot { (it as? SyncItem.Live)?.record.let { r -> r is Vehicle || r is Template || r is Vehicle || r is HiveTypeSetting || r is HarvestRemoval || r is HarvestExtraction || r is HarvestContainer || r is ContainerType } }.map { item ->
            val record = (item as? SyncItem.Live)?.record
            if (record is OwnHiveType) SyncItem.Live(record.copy(removalAllowed = true, combWeight = null, prefix = "WA-", labelSize = null)) else item
        }
        assertEquals(file.copy(items = expected).withoutLaterRecords(), read)
    }

    @Test
    fun `HT-11 format 6 holds the changes of the predefined types after all other arrays, and the new fields of the own types`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals("hiveTypeSettings", root.keys.toList().dropLast(23).last())
        val setting = root["hiveTypeSettings"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "code", "name", "colour", "removalAllowed", "combWeightGrams", "prefix", "labelWidthMm", "labelHeightMm"),
            setting.keys.toList(),
        )
        assertEquals(listOf("\"DADANT\"", "\"Dadant 12\"", "\"TEAL\"", "true", "2250"), listOf("code", "name", "colour", "removalAllowed", "combWeightGrams").map { setting[it].toString() })
        val own = root["ownHiveTypes"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("false", "1800"), listOf(own["removalAllowed"].toString(), own["combWeightGrams"].toString()))
    }

    @Test
    fun `HT-11 a file of format 5 is read, honey can be removed from its own types and no predefined type was changed`() {
        val read = (SyncFileCodec.decode(example(5)) as SyncDecodeResult.Ok).file

        val expected = file.items.filterNot { (it as? SyncItem.Live)?.record.let { r -> r is Vehicle || r is HiveTypeSetting || r is HarvestRemoval || r is HarvestExtraction || r is HarvestContainer || r is ContainerType } }.map { item ->
            val record = (item as? SyncItem.Live)?.record
            if (record is OwnHiveType) SyncItem.Live(record.copy(removalAllowed = true, combWeight = null, prefix = "WA-", labelSize = null)) else item
        }
        assertEquals(file.copy(items = expected).withoutLaterRecords(), read)
    }

    @Test
    fun `HV-12 format 6 holds the removals after all other arrays, with every field of the data model`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals("harvestRemovals", root.keys.toList().dropLast(22).last())
        val removal = root["harvestRemovals"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "colonyId", "date", "combs", "amountGrams", "amountEntered", "honeyType", "personId", "extractionId"),
            removal.keys.toList(),
        )
        assertEquals(listOf("\"2026-07-10\"", "6", "13500", "false", "\"Linde\"", "null"), listOf("date", "combs", "amountGrams", "amountEntered", "honeyType", "extractionId").map { removal[it].toString() })
    }

    @Test
    fun `HV-22 format 6 holds the extractions after all other arrays, with every field of the data model`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals("harvestExtractions", root.keys.toList().dropLast(21).last())
        val extraction = root["harvestExtractions"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "batchId", "date", "personId", "amountGrams", "waterMilli"), extraction.keys.toList())
        assertEquals(listOf("\"2026-07-12\"", "38500"), listOf("date", "amountGrams").map { extraction[it].toString() })
    }

    @Test
    fun `HV-26 format 6 holds the containers after all other arrays, and the batches name their container`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals("harvestContainers", root.keys.toList().dropLast(20).last())
        val container = root["harvestContainers"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "name", "typeId"), container.keys.toList())
        val batch = root["harvestBatches"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("\"${SyncFixtures.id(21)}\"", "\"2026-07-20\""), listOf(batch["containerId"].toString(), batch["emptiedOn"].toString()))
    }

    @Test
    fun `HV-26 a file of format 5 is read, its batches are in no container`() {
        val read = (SyncFileCodec.decode(example(5)) as SyncDecodeResult.Ok).file

        val batch = read.items.map { (it as? SyncItem.Live)?.record }.filterIsInstance<HarvestBatch>().single()
        assertEquals(listOf(null, null), listOf(batch.containerId, batch.emptiedOn))
    }

    @Test
    fun `HV-28 HT-13 HT-14 format 7 holds the container types after all other arrays, and the label size and prefix of every type`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals("containerTypes", root.keys.toList().let { it[it.size - 20] })
        val type = root["containerTypes"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "name", "prefix", "labelWidthMm", "labelHeightMm"), type.keys.toList())
        assertEquals(listOf("\"Eimer\"", "\"EI-\"", "45", "50"), listOf("name", "prefix", "labelWidthMm", "labelHeightMm").map { type[it].toString() })
        val own = root["ownHiveTypes"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("prefix", "labelWidthMm", "labelHeightMm"), own.keys.toList().takeLast(3))
        assertEquals(listOf("\"W-\"", "50", "55"), listOf("prefix", "labelWidthMm", "labelHeightMm").map { own[it].toString() })
        val container = root["harvestContainers"]!!.jsonArray.single().jsonObject
        assertEquals("\"${SyncFixtures.id(22)}\"", container["typeId"].toString())
    }

    @Test
    fun `HV-28 HT-14 a file of format 6 is read, own types get a prefix from their name and nothing has a label size or a container type`() {
        val read = (SyncFileCodec.decode(example(6)) as SyncDecodeResult.Ok).file
        val records = read.items.mapNotNull { (it as? SyncItem.Live)?.record }

        assertTrue(records.none { it is ContainerType })
        val own = records.filterIsInstance<OwnHiveType>().single()
        assertEquals(listOf(HiveTypePrefixes.suggest(own.name), null), listOf(own.prefix, own.labelSize))
        records.filterIsInstance<HiveTypeSetting>().forEach { assertEquals(listOf(null, null), listOf(it.prefix, it.labelSize)) }
        records.filterIsInstance<HarvestContainer>().forEach { assertEquals(null, it.typeId) }
    }

    @Test
    fun `HV-30 format 8 gives every task its container after its other fields`() {
        val tasks = json(SyncFileCodec.encode(file))["tasks"]!!.jsonArray.map { it.jsonObject }

        // RS-21: the series and step of format 28 follow the container.
        tasks.forEach { assertEquals("containerId", it.keys.toList().dropLast(2).last()) }
        assertEquals("\"${SyncFixtures.id(21)}\"", tasks.single { it["title"].toString() == "\"Rühren\"" }["containerId"].toString())
    }

    @Test
    fun `HV-30 a file of format 7 is read, and its tasks name no container`() {
        val read = (SyncFileCodec.decode(example(7)) as SyncDecodeResult.Ok).file
        val tasks = read.items.mapNotNull { (it as? SyncItem.Live)?.record as? Task }

        assertTrue(tasks.isNotEmpty())
        tasks.forEach { assertEquals(null, it.containerId) }
    }

    @Test
    fun `AT-04 AT-12 format 9 holds the attachments and the purchases after all other arrays, and treatments name their purchase`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals(listOf("attachments", "medicinePurchases"), root.keys.toList().dropLast(17).takeLast(2))
        val photo = root["attachments"]!!.jsonArray.map { it.jsonObject }.single { it["kind"].toString() == "\"PHOTO\"" }
        assertEquals(
            listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "inspectionId", "purchaseId", "analysisId", "bookingId", "koerungId", "kind", "hash", "mimeType", "sizeBytes", "fileName", "position"),
            photo.keys.toList(),
        )
        assertEquals(listOf("null", "\"image/jpeg\"", "412000", "null", "0"), listOf("purchaseId", "mimeType", "sizeBytes", "fileName", "position").map { photo[it].toString() })
        val purchase = root["medicinePurchases"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf("product", "activeIngredient", "batchNumber", "purchasedOn", "supplier", "quantity", "notes"),
            purchase.keys.toList().drop(5),
        )
        val treatment = root["treatments"]!!.jsonArray.single().jsonObject
        assertEquals("purchaseId", treatment.keys.last())
        assertEquals("\"${SyncFixtures.id(25)}\"", treatment["purchaseId"].toString())
    }

    @Test
    fun `AT-12 a file of format 8 is read, there are no attachments or purchases and no treatment names one`() {
        val read = (SyncFileCodec.decode(example(8)) as SyncDecodeResult.Ok).file
        val records = read.items.mapNotNull { (it as? SyncItem.Live)?.record }

        assertTrue(records.none { it is Attachment || it is MedicinePurchase })
        records.filterIsInstance<Treatment>().forEach { assertEquals(null, it.purchaseId) }
    }

    @Test
    fun `BU-09 format 10 holds the vehicles last in the beekeeping file, with every field of the data model`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals(listOf("medicinePurchases", "vehicles"), root.keys.toList().dropLast(16).takeLast(2))
        val vehicle = root["vehicles"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("name", "plate", "active"), vehicle.keys.toList().drop(5))
        assertEquals(listOf("\"Transporter\"", "\"BZ 123 AB\"", "true"), listOf("name", "plate", "active").map { vehicle[it].toString() })
    }

    @Test
    fun `BU-04 BU-07 a person file has the header with the person and only the records of that person`() {
        val text = SyncFileCodec.encode(SyncFixtures.personFile)
        val root = json(text)

        assertTrue(text.startsWith("{\"format\":\"hivedirector-sync\",\"formatVersion\":29,\"area\":\"person\",\"personId\":\"${SyncFixtures.person.meta.id}\",\"writtenAt\":"), text.take(150))
        assertEquals(listOf("devices", "timeEntries", "trips"), root.keys.toList().drop(6))
        val entry = root["timeEntries"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf("personId", "date", "durationMinutes", "activity", "apiaryId", "colonyId", "notes", "createdBy"),
            entry.keys.toList().drop(5),
        )
        val trip = root["trips"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf("personId", "vehicleId", "date", "distanceKm", "startKm", "endKm", "fromApiaryId", "fromText", "toApiaryId", "toText", "purpose", "createdBy", "fromHome", "toHome"),
            trip.keys.toList().drop(5),
        )
    }

    @Test
    fun `BU-04 a person file is read back and writing it again gives the same text`() {
        val text = SyncFileCodec.encode(SyncFixtures.personFile)
        val read = SyncFileCodec.decode(text, SyncFixtures.personFile.area)

        assertEquals(SyncDecodeResult.Ok(SyncFixtures.personFile), read)
        assertEquals(text, SyncFileCodec.encode((read as SyncDecodeResult.Ok).file))
    }

    @Test
    fun `BU-04 the records of other persons are neither written to a person file nor read from it`() {
        val stranger = SyncFixtures.timeEntry.copy(meta = SyncFixtures.meta(31), personId = SyncFixtures.id(99))
        val mixed = SyncFixtures.personFile.copy(items = SyncFixtures.personFile.items + SyncItem.Live(stranger))

        val written = SyncFileCodec.encode(mixed)
        assertEquals(1, json(written)["timeEntries"]!!.jsonArray.size)

        // A file with a foreign record in it, as a broken or forged writer could leave it: the record is ignored.
        val other = SyncArea.Person(SyncFixtures.id(99))
        val forged = SyncFileCodec.encode(SyncFile(SyncFixtures.AT, SyncFixtures.DEVICE_A, emptyMap(), listOf(SyncItem.Live(stranger)), other))
            .replace("\"personId\":\"${SyncFixtures.id(99)}\",\"writtenAt", "\"personId\":\"${SyncFixtures.person.meta.id}\",\"writtenAt")
        val read = (SyncFileCodec.decode(forged, SyncFixtures.personFile.area) as SyncDecodeResult.Ok).file
        assertEquals(emptyList<SyncItem>(), read.items)
        val ids = (SyncFileCodec.decode(written, SyncFixtures.personFile.area) as SyncDecodeResult.Ok).file.items.map { it.meta.id }
        assertFalse(stranger.meta.id in ids)
    }

    @Test
    fun `BU-04 SY-07 a file of another area or another person is damaged for the folder it lies in`() {
        val person = SyncFileCodec.encode(SyncFixtures.personFile)
        val bees = SyncFileCodec.encode(file)

        assertEquals(SyncDecodeResult.Damaged("file of another area"), SyncFileCodec.decode(person, SyncArea.Bees))
        assertEquals(SyncDecodeResult.Damaged("file of another area"), SyncFileCodec.decode(bees, SyncFixtures.personFile.area))
        assertEquals(SyncDecodeResult.Damaged("file of another area"), SyncFileCodec.decode(person, SyncArea.Person(SyncFixtures.id(99))))
    }

    @Test
    fun `AT-12 BU-09 a file of format 9 is read as a beekeeping file without vehicles`() {
        val read = (SyncFileCodec.decode(example(9)) as SyncDecodeResult.Ok).file

        assertEquals(SyncArea.Bees, read.area)
        assertTrue(read.items.none { it.kind == RecordKind.VEHICLE })
    }

    @Test
    fun `AT-09 a photo is deleted with its inspection and a receipt with its purchase`() {
        assertEquals(SyncFixtures.inspection.meta.id, SyncFixtures.photo.parentId)
        assertEquals(SyncFixtures.purchase.meta.id, SyncFixtures.receipt.parentId)
    }

    /** Files before the containers (HV-26) hold batches that are in no container, no task of a container (HV-30), no attachment and no purchase (AT-12), no quality data (HQ-12). */
    /** The file as a format before 6 holds it: without the records and fields that later formats added. */
    private fun SyncFile.withoutLaterRecords(): SyncFile = copy(
        items = items.mapNotNull { item ->
            when (val record = (item as? SyncItem.Live)?.record) {
                is HarvestBatch -> SyncItem.Live(record.copy(containerId = null, emptiedOn = null, qualityClass = null, qualityMark = false))
                is HarvestAnalysis, is HarvestFilling, is HarvestLiquefaction, is HarvestCleaning -> null
                // RS-21: series and their tasks came with format 28.
                is Task -> item.takeIf { record.containerId == null && record.rearingSeriesId == null }
                is Attachment, is MedicinePurchase -> null
                is Treatment -> SyncItem.Live(record.copy(purchaseId = null))
                is Contact, is StockItem, is StockBooking, is NeedleTest, is SugarTest, is BreedingAssessment, is KoerungResult, is ColonyFormation -> null
                is Colony -> SyncItem.Live(record.copy(breedingExclusion = null, inspectionSkippedOn = null))
                // BT-01, BT-03: the breeding traits came with format 16.
                is Inspection -> SyncItem.Live(record.copy(gentleness = null, calmness = null, swarmTendency = null))
                // FD-12: feeding templates came with format 26.
                is Template -> if (record.content is TemplateContent.Feeding) null else SyncItem.Live(
                    record.copy(
                        content = (record.content as? TemplateContent.Inspection)
                            ?.copy(gentleness = null, calmness = null, swarmTendency = null) ?: record.content,
                    ),
                )
                // CB-02: the combs and boxes came with format 22.
                is CombChange -> null
                // FD-15: feedings and feeding templates came with format 26.
                is Feeding -> null
                // CA-17: the events came with format 27.
                is CalendarEvent -> null
                // RS-21: stations, series and mating nucs came with format 28.
                is MatingStation, is RearingSeries, is RearingCell -> null
                is Apiary -> SyncItem.Live(record.copy(contactId = null))
                // QN-15: before format 14 the colony carried its queen, which the upgrade turns into a queen of her own.
                is Queen -> if (record.rearingSeriesId != null) null else SyncItem.Live(takenOverQueen.first)
                is QueenAssignment -> SyncItem.Live(takenOverQueen.second)
                else -> item
            }
        },
    )

    /** The queen and assignment the upgrade makes from the colony of the older example files (2025, marked, "Carnica"). */
    private val takenOverQueen by lazy {
        val colony = SyncFixtures.colony
        Queens.takenOver(colony.meta.id, 2025, true, "Carnica", colony.meta.updatedAt, colony.meta.updatedBy, listOf(SyncFixtures.placement.from))!!
    }

    @Test
    fun `HQ-12 format 11 holds the analyses last, batches with class and mark, extractions with water and lab reports with their analysis`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals(listOf("harvestAnalyses", "harvestFillings", "harvestLiquefactions", "harvestCleanings"), root.keys.toList().dropLast(12).takeLast(4))
        val analysis = root["harvestAnalyses"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf(
                "batchId", "date", "lab", "waterMilli", "hmfMilli", "diastaseMilli", "sugarSumMilli", "sucroseMilli", "insolubleMilli",
                "freeAcidsMilli", "conductivityMilli", "notes",
            ),
            analysis.keys.toList().drop(5),
        )
        val batch = root["harvestBatches"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("qualityClass", "qualityMark"), batch.keys.toList().takeLast(2))
        assertEquals(listOf("\"HEATHER\"", "true"), listOf(batch["qualityClass"].toString(), batch["qualityMark"].toString()))
        val extraction = root["harvestExtractions"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("amountGrams", "waterMilli"), extraction.keys.toList().takeLast(2))
        val report = root["attachments"]!!.jsonArray.map { it.jsonObject }.single { it["kind"].toString() == "\"LAB_REPORT\"" }
        assertEquals(listOf("inspectionId", "purchaseId", "analysisId"), report.keys.toList().drop(5).take(3))
        assertEquals("\"${SyncFixtures.analysis.meta.id}\"", report["analysisId"].toString())
    }

    @Test
    fun `HQ-12 a file of format 10 is read without analyses, batches have no class and no mark, extractions no water`() {
        val read = (SyncFileCodec.decode(example(10)) as SyncDecodeResult.Ok).file
        val records = read.items.filterIsInstance<SyncItem.Live>().map { it.record }

        assertTrue(read.items.none { it.kind == RecordKind.HARVEST_ANALYSIS })
        records.filterIsInstance<de.oswaldpitscheider.hivedirector.core.model.HarvestBatch>().forEach {
            assertEquals(null, it.qualityClass)
            assertFalse(it.qualityMark)
        }
        records.filterIsInstance<de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction>().forEach { assertEquals(null, it.waterMilli) }
        records.filterIsInstance<de.oswaldpitscheider.hivedirector.core.model.Attachment>().forEach { assertEquals(null, it.analysisId) }
    }

    @Test
    fun `HQ-06 HQ-12 a lab report is deleted with its analysis, and an analysis with its batch`() {
        assertEquals(SyncFixtures.analysis.meta.id, SyncFixtures.labReport.parentId)
        assertEquals(SyncFixtures.batch.meta.id, SyncFixtures.analysis.parentId)
    }

    @Test
    fun `HQ-12 format 11 holds the fillings and the re-liquefyings with every field of the data model`() {
        val root = json(SyncFileCodec.encode(file))

        val filling = root["harvestFillings"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("batchId", "date", "jars", "labelFrom", "labelTo", "jarGrams", "jarItemId", "lidItemId", "labelItemId", "notes"), filling.keys.toList().drop(5))
        assertEquals(listOf("40", "1001", "1040", "500"), listOf("jars", "labelFrom", "labelTo", "jarGrams").map { filling[it].toString() })
        val liquefaction = root["harvestLiquefactions"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("batchId", "date", "honeyCelsius", "device", "deviceCelsius", "notes"), liquefaction.keys.toList().drop(5))
        assertEquals(listOf("38", "\"Auftaugerät A\"", "45"), listOf("honeyCelsius", "device", "deviceCelsius").map { liquefaction[it].toString() })
    }

    @Test
    fun `HQ-12 a file of format 10 is read without fillings and re-liquefyings`() {
        val read = (SyncFileCodec.decode(example(10)) as SyncDecodeResult.Ok).file

        assertTrue(read.items.none { it.kind == RecordKind.HARVEST_FILLING || it.kind == RecordKind.HARVEST_LIQUEFACTION })
    }

    @Test
    fun `HQ-12 format 11 holds the cleanings with every field of the data model, the sets as texts of codes`() {
        val cleaning = json(SyncFileCodec.encode(file))["harvestCleanings"]!!.jsonArray.single().jsonObject

        assertEquals(listOf("date", "cleaned", "checked", "agent", "personId", "notes"), cleaning.keys.toList().drop(5))
        assertEquals(listOf("\"ROOM,EQUIPMENT\"", "\"RUST,LIDS\"", "\"Geschirrspülmittel\""), listOf("cleaned", "checked", "agent").map { cleaning[it].toString() })
    }

    @Test
    fun `HQ-12 a file of format 10 is read without cleanings`() {
        val read = (SyncFileCodec.decode(example(10)) as SyncDecodeResult.Ok).file

        assertTrue(read.items.none { it.kind == RecordKind.HARVEST_CLEANING })
    }

    @Test
    fun `AC-12 format 12 holds the contacts last with every field of the data model, and apiaries name their contact`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals(listOf("contacts", "stockItems", "stockBookings"), root.keys.toList().dropLast(9).takeLast(3))
        val contact = root["contacts"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("name", "phone", "notes"), contact.keys.toList().drop(5))
        assertEquals(listOf("\"Anna Huber\"", "\"+39 0471 123456\""), listOf("name", "phone").map { contact[it].toString() })
        val apiary = root["apiaries"]!!.jsonArray.single().jsonObject
        assertEquals("\"${SyncFixtures.contact.meta.id}\"", apiary["contactId"].toString())
    }

    @Test
    fun `AC-16 contacts are in the beekeeping file only, never in the file of a person`() {
        val withContact = SyncFixtures.personFile.copy(items = SyncFixtures.personFile.items + SyncItem.Live(SyncFixtures.contact))

        val root = json(SyncFileCodec.encode(withContact))

        assertEquals(listOf("devices", "timeEntries", "trips"), root.keys.toList().drop(6))
        assertFalse(RecordKind.CONTACT.personal)
    }

    @Test
    fun `AC-13 a file of format 11 is read without contacts, and no apiary has a contact`() {
        val read = (SyncFileCodec.decode(example(11)) as SyncDecodeResult.Ok).file

        assertTrue(read.items.none { it.kind == RecordKind.CONTACT })
        val apiaries = read.items.filterIsInstance<SyncItem.Live>().map { it.record }.filterIsInstance<Apiary>()
        assertTrue(apiaries.isNotEmpty())
        apiaries.forEach { assertEquals(null, it.contactId) }
    }

    @Test
    fun `ST-13 format 13 holds the stock items and bookings last in the beekeeping file, and fillings name their items`() {
        val root = json(SyncFileCodec.encode(file))

        val item = root["stockItems"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("name", "kind", "unit", "minimumMilli", "place", "active", "notes"), item.keys.toList().drop(5))
        assertEquals(listOf("\"JARS\"", "\"PIECE\"", "100000"), listOf("kind", "unit", "minimumMilli").map { item[it].toString() })
        val booking = root["stockBookings"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("itemId", "date", "quantityMilli", "reason", "notes"), booking.keys.toList().drop(5))
        val filling = root["harvestFillings"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf("batchId", "date", "jars", "labelFrom", "labelTo", "jarGrams", "jarItemId", "lidItemId", "labelItemId", "notes"),
            filling.keys.toList().drop(5),
        )
        assertEquals("\"${SyncFixtures.stockItem.meta.id}\"", filling["jarItemId"].toString())
    }

    @Test
    fun `ST-13 a file of format 12 is read without stock, and no filling names an item`() {
        val read = (SyncFileCodec.decode(example(12)) as SyncDecodeResult.Ok).file

        assertTrue(read.items.none { it.kind == RecordKind.STOCK_ITEM || it.kind == RecordKind.STOCK_BOOKING })
        val fillings = read.items.filterIsInstance<SyncItem.Live>().map { it.record }.filterIsInstance<HarvestFilling>()
        assertTrue(fillings.isNotEmpty())
        fillings.forEach { assertEquals(listOf(null, null, null), listOf(it.jarItemId, it.lidItemId, it.labelItemId)) }
    }

    @Test
    fun `QN-18 format 14 holds the queens and their assignments last in the beekeeping file with every field, colonies without queen fields`() {
        val root = json(SyncFileCodec.encode(file))

        val queen = root["queens"]!!.jsonArray.map { it.jsonObject }.single { it["id"].toString() == "\"${SyncFixtures.queen.meta.id}\"" }
        assertEquals(
            listOf(
                "studbookNumber", "year", "marked", "clipped", "breed", "line", "origin", "status", "statusDate", "motherId", "motherText",
                "father", "fatherQueenId", "fatherText", "mating", "matingPlace", "matingDate", "notes", "rearingSeriesId",
            ),
            queen.keys.toList().drop(5),
        )
        assertEquals(listOf("\"CARNICA\"", "\"OWN_REARING\"", "\"DRONE_COLONY\"", "\"MATING_STATION\""), listOf("breed", "origin", "father", "mating").map { queen[it].toString() })
        val assignment = root["queenAssignments"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("colonyId", "queenId", "from", "to"), assignment.keys.toList().drop(5))
        assertEquals(listOf("stockBookings", "queens", "queenAssignments"), root.keys.toList().dropLast(7).takeLast(3))
        assertEquals(
            listOf("name", "origin", "originNotes", "status", "inspectionIntervalDays", "notes", "breedingExclusion", "inspectionSkippedOn"),
            root["colonies"]!!.jsonArray.single().jsonObject.keys.toList().drop(5),
        )
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `BT-09 BT-10 BT-12 format 15 holds the Varroa tests last in the beekeeping file with every field, and the exclusion on the colony`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals(listOf("colonyId", "date", "cellsTested", "cellsCleared"), root["needleTests"]!!.jsonArray.single().jsonObject.keys.toList().drop(5))
        assertEquals(
            listOf("colonyId", "date", "grossWeightTenths", "emptyWeightTenths", "mites"),
            root["sugarTests"]!!.jsonArray.single().jsonObject.keys.toList().drop(5),
        )
        assertEquals(listOf("queenAssignments", "needleTests", "sugarTests"), root.keys.toList().dropLast(5).takeLast(3))
        assertEquals("\"CHALKBROOD\"", root["colonies"]!!.jsonArray.single().jsonObject["breedingExclusion"].toString())
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `BT-01 BT-03 format 16 holds the three traits at the end of the inspections and of the templates`() {
        val root = json(SyncFileCodec.encode(file))

        val inspection = root["inspections"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("personId", "gentleness", "calmness", "swarmTendency"), inspection.keys.toList().takeLast(4))
        assertEquals(listOf("7", "6", "8"), listOf("gentleness", "calmness", "swarmTendency").map { inspection[it].toString() })
        val templates = root["templates"]!!.jsonArray.map { it.jsonObject }
        assertEquals(listOf("notes", "gentleness", "calmness", "swarmTendency"), templates.first().keys.toList().dropLast(3).takeLast(4))
        assertEquals(listOf("null", "8", "null", "null"), templates.map { it["gentleness"].toString() })
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `BT-06 format 17 holds the breeding assessments last in the beekeeping file with every field`() {
        val root = json(SyncFileCodec.encode(file))

        val assessment = root["breedingAssessments"]!!.jsonArray.single().jsonObject
        assertEquals(listOf("colonyId", "year", "springDevelopment", "earlyFlowStrength", "winteringIn", "winteringOut"), assessment.keys.toList().drop(5))
        assertEquals(listOf("2025", "7", "5", "9", "7"), listOf("year", "springDevelopment", "earlyFlowStrength", "winteringIn", "winteringOut").map { assessment[it].toString() })
        assertEquals("breedingAssessments", root.keys.toList().dropLast(4).last())
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `KO-01 KO-02 format 18 holds the Körung results last in the beekeeping file with every field and the counts as an object`() {
        val root = json(SyncFileCodec.encode(file))

        val result = root["koerungResults"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf("queenId", "date", "kind", "workers", "drones", "cubitalIndexHundredths", "hantelIndexHundredths", "discoidalShiftHundredths", "counts"),
            result.keys.toList().drop(5),
        )
        assertEquals("\"FULL\"", result["kind"].toString())
        assertEquals("-35", result["discoidalShiftHundredths"].toString())
        assertEquals("""{"FELT_EQUAL":20,"HAIR_MEDIUM":15,"HAIR_SHORT":35}""", result["counts"].toString())
        assertEquals("koerungResults", root.keys.toList().dropLast(3).last())
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `CF-09 CF-16 format 20 holds the colony formations last in the beekeeping file with every field`() {
        val root = json(SyncFileCodec.encode(file))

        val formation = root["colonyFormations"]!!.jsonArray.map { it.jsonObject }.single { it["id"].toString() == "\"${SyncFixtures.colonyFormation.meta.id}\"" }
        assertEquals(
            listOf("colonyId", "kind", "date", "motherColonyId", "broodFrames", "foodFrames", "queenGiven", "queenId", "source", "notes", "rearingSeriesId"),
            formation.keys.toList().drop(5),
        )
        assertEquals("\"BROOD_SPLIT\"", formation["kind"].toString())
        assertEquals("\"QUEEN\"", formation["queenGiven"].toString())
        assertEquals("null", formation["source"].toString())
        assertEquals("colonyFormations", root.keys.toList().dropLast(2).last())
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `CF-16 a file of format 19 is read without colony formations`() {
        val read = (SyncFileCodec.decode(example(19)) as SyncDecodeResult.Ok).file

        assertTrue(read.items.none { it.kind == RecordKind.COLONY_FORMATION })
    }

    @Test
    fun `KO-05 format 19 holds the owner koerungId after bookingId in every attachment, and the paper names its result`() {
        val root = json(SyncFileCodec.encode(file))

        val attachments = root["attachments"]!!.jsonArray.map { it.jsonObject }
        assertTrue(attachments.all { it.keys.toList().let { keys -> keys.indexOf("koerungId") == keys.indexOf("bookingId") + 1 } })
        val paper = attachments.single { it["kind"].toString() == "\"KOERUNG_PAPER\"" }
        assertEquals("\"${SyncFixtures.koerungResult.meta.id}\"", paper["koerungId"].toString())
        assertEquals(SyncFixtures.koerungResult.meta.id, SyncFixtures.koerungPaper.parentId)
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `KO-05 a file of format 18 is read with no paper and every attachment without an owner koerungId`() {
        val read = (SyncFileCodec.decode(example(18)) as SyncDecodeResult.Ok).file
        val attachments = read.items.filterIsInstance<SyncItem.Live>().map { it.record }.filterIsInstance<Attachment>()

        assertTrue(attachments.isNotEmpty())
        assertTrue(attachments.all { it.koerungId == null })
    }

    @Test
    fun `KO-01 a file of format 17 is read without Körung results`() {
        val read = (SyncFileCodec.decode(example(17)) as SyncDecodeResult.Ok).file

        assertTrue(read.items.none { it.kind == RecordKind.KOERUNG_RESULT })
    }

    @Test
    fun `BT-06 a file of format 16 is read without assessments`() {
        val read = (SyncFileCodec.decode(example(16)) as SyncDecodeResult.Ok).file

        assertTrue(read.items.none { it.kind == RecordKind.BREEDING_ASSESSMENT })
    }

    @Test
    fun `BT-01 a file of format 15 is read with no trait on any inspection or template`() {
        val read = (SyncFileCodec.decode(example(15)) as SyncDecodeResult.Ok).file
        val records = read.items.filterIsInstance<SyncItem.Live>().map { it.record }

        assertNull(records.filterIsInstance<Inspection>().single().gentleness)
        assertNull(records.filterIsInstance<Inspection>().single().swarmTendency)
        assertEquals(setOf<Any?>(null), records.filterIsInstance<Template>().mapNotNull { it.content as? TemplateContent.Inspection }.map { it.calmness }.toSet())
    }

    @Test
    fun `SY-22 a file of format 23 is read with no year files, and format 24 keeps their fingerprints`() {
        val old = (SyncFileCodec.decode(example(23)) as SyncDecodeResult.Ok).file
        val current = (SyncFileCodec.decode(example(24)) as SyncDecodeResult.Ok).file

        assertEquals(emptyMap<Int, String>(), old.yearFiles)
        assertEquals(emptyMap<Int, String>(), current.yearFiles)
        val withYears = file.copy(yearFiles = mapOf(2021 to "aa", 2019 to "bb"))
        val text = SyncFileCodec.encode(withYears)
        assertTrue(text.contains("\"yearFiles\":{\"2019\":\"bb\",\"2021\":\"aa\"}"), text.take(300))
        assertEquals(SyncDecodeResult.Ok(withYears), SyncFileCodec.decode(text))
    }

    @Test
    fun `SY-22 a year file holds only the six dated kinds and reads back as such`() {
        val area = SyncArea.BeesYear(2020)
        val old = LocalDate.of(2020, 5, 5)
        val items = listOf(SyncItem.Live(SyncFixtures.inspection.copy(date = old)), SyncItem.Live(SyncFixtures.apiary))
        val text = SyncFileCodec.encode(SyncFile(file.writtenAt, file.writtenBy, emptyMap(), items, area))
        val root = json(text)

        assertEquals("\"bees\"", root["area"].toString())
        assertEquals(1, root["inspections"]!!.jsonArray.size)
        assertTrue("apiaries" !in root && "colonies" !in root && "yearFiles" !in root && "devices" !in root)
        assertEquals(listOf(items.first()), (SyncFileCodec.decode(text, area) as SyncDecodeResult.Ok).file.items)
        assertTrue(SyncFileCodec.decode(text, SyncArea.Bees) is SyncDecodeResult.Damaged)
    }

    @Test
    fun `VL-10 a person file keeps home, and a file of format 28 without the fields is read with no trip at home`() {
        val home = SyncFixtures.personFile.copy(items = listOf(SyncItem.Live(SyncFixtures.trip.copy(fromApiaryId = null, fromHome = true, toHome = true))))
        val text = SyncFileCodec.encode(home)
        fun trip(content: String) = (SyncFileCodec.decode(content, home.area) as SyncDecodeResult.Ok).file.items
            .filterIsInstance<SyncItem.Live>().map { it.record }.filterIsInstance<Trip>().single()

        assertEquals(listOf(true, true), trip(text).let { listOf(it.fromHome, it.toHome) })
        val old = trip(text.replace("\"formatVersion\":29", "\"formatVersion\":28").replace(Regex(",\"(from|to)Home\":(true|false)"), ""))
        assertEquals(listOf(false, false), listOf(old.fromHome, old.toHome))
    }

    @Test
    fun `TT-06 VL-07 a person file keeps the creating device, and a file of format 24 without it is read with none`() {
        fun records(text: String) = (SyncFileCodec.decode(text, SyncFixtures.personFile.area) as SyncDecodeResult.Ok).file.items
            .filterIsInstance<SyncItem.Live>().map { it.record }
        val text = SyncFileCodec.encode(SyncFixtures.personFile)
        val current = records(text)
        val old = records(
            text.replace("\"formatVersion\":29", "\"formatVersion\":24").replace(Regex(",\"createdBy\":(null|\"[0-9a-f-]+\")"), ""),
        )

        assertEquals(SyncFixtures.DEVICE_B, current.filterIsInstance<TimeEntry>().single().createdBy)
        assertNull(current.filterIsInstance<Trip>().single().createdBy)
        assertNull(old.filterIsInstance<TimeEntry>().single().createdBy)
        assertNull(old.filterIsInstance<Trip>().single().createdBy)
    }

    @Test
    fun `RM-42 a file of format 22 is read with no skipped inspection on any colony, and format 23 keeps the date`() {
        val old = (SyncFileCodec.decode(example(22)) as SyncDecodeResult.Ok).file
        val current = (SyncFileCodec.decode(example(23)) as SyncDecodeResult.Ok).file

        assertNull(old.items.filterIsInstance<SyncItem.Live>().map { it.record }.filterIsInstance<Colony>().single().inspectionSkippedOn)
        assertEquals(
            LocalDate.of(2026, 11, 20),
            current.items.filterIsInstance<SyncItem.Live>().map { it.record }.filterIsInstance<Colony>().single().inspectionSkippedOn,
        )
    }

    @Test
    fun `BT-12 a file of format 14 is read without tests and with no colony excluded from breeding`() {
        val read = (SyncFileCodec.decode(example(14)) as SyncDecodeResult.Ok).file
        val records = read.items.filterIsInstance<SyncItem.Live>().map { it.record }

        assertTrue(records.none { it is NeedleTest || it is SugarTest })
        assertNull(records.filterIsInstance<Colony>().single().breedingExclusion)
    }

    @Test
    fun `QN-15 a file of format 13 is read with a queen and an assignment for each colony with queen fields`() {
        val read = (SyncFileCodec.decode(example(13)) as SyncDecodeResult.Ok).file
        val records = read.items.filterIsInstance<SyncItem.Live>().map { it.record }
        val colony = records.filterIsInstance<Colony>().single()

        val (queen, assignment) = Queens.takenOver(
            colony.meta.id, 2025, true, "Carnica", colony.meta.updatedAt, colony.meta.updatedBy, listOf(LocalDate.of(2026, 5, 1)),
        )!!
        assertEquals(listOf(queen), records.filterIsInstance<Queen>())
        assertEquals(listOf(assignment), records.filterIsInstance<QueenAssignment>())
    }

    @Test
    fun `QN-15 an older file is upgraded through format 13, and a colony without queen fields gets no queen`() {
        val text = example(13)
            .replace("\"queenYear\":2025,\"queenMarked\":true,\"queenNotes\":\"Carnica\"", "\"queenYear\":null,\"queenMarked\":null,\"queenNotes\":null")

        val read = (SyncFileCodec.decode(text) as SyncDecodeResult.Ok).file
        val older = (SyncFileCodec.decode(example(2)) as SyncDecodeResult.Ok).file

        assertTrue(read.items.none { it.kind == RecordKind.QUEEN || it.kind == RecordKind.QUEEN_ASSIGNMENT })
        assertEquals(1, older.items.count { it.kind == RecordKind.QUEEN })
    }

    @Test
    fun `BU-10 BU-11 a business file has its header and the business records with every field of the data model`() {
        val text = SyncFileCodec.encode(SyncFixtures.businessFile)
        val root = json(text)

        assertTrue(text.startsWith("{\"format\":\"hivedirector-sync\",\"formatVersion\":29,\"area\":\"business\",\"writtenAt\":"), text.take(120))
        assertEquals(
            listOf("devices", "bookingSubcategories", "bookings", "products", "customers", "sales", "saleLines", "honeyCorrections", "attachments"),
            root.keys.toList().drop(5),
        )
        fun fields(array: String) = root[array]!!.jsonArray.single().jsonObject.keys.toList().drop(5)
        assertEquals(listOf("category", "name"), fields("bookingSubcategories"))
        assertEquals(
            listOf("type", "date", "category", "subcategoryId", "amountCents", "vatPermille", "description", "stockBookingId", "notes"),
            fields("bookings"),
        )
        assertEquals(listOf("name", "honeyType", "jarGrams", "consumerPriceCents", "retailerPriceCents", "active"), fields("products"))
        assertEquals(listOf("name", "retailer", "phone", "address", "notes", "active"), fields("customers"))
        assertEquals(listOf("date", "customerId", "notes"), fields("sales"))
        assertEquals(listOf("saleId", "productId", "batchId", "jarGrams", "jars", "grams", "unitPriceCents", "vatPermille"), fields("saleLines"))
        assertEquals(listOf("batchId", "date", "jarGrams", "jars", "grams", "reason", "notes"), fields("honeyCorrections"))
        assertEquals("\"${SyncFixtures.booking.meta.id}\"", root["attachments"]!!.jsonArray.single().jsonObject["bookingId"].toString())
    }

    @Test
    fun `BU-10 a business file is read back and writing it again gives the same text`() {
        val text = SyncFileCodec.encode(SyncFixtures.businessFile)
        val read = SyncFileCodec.decode(text, SyncArea.Business)

        assertEquals(SyncDecodeResult.Ok(SyncFixtures.businessFile), read)
        assertEquals(text, SyncFileCodec.encode((read as SyncDecodeResult.Ok).file))
    }

    @Test
    fun `BU-11 receipts of bookings are in the business file only, other attachments and the stock in the beekeeping file only`() {
        val everything = file.copy(items = file.items + SyncFixtures.businessFile.items)

        val bees = (SyncFileCodec.decode(SyncFileCodec.encode(everything)) as SyncDecodeResult.Ok).file
        val business = (SyncFileCodec.decode(SyncFileCodec.encode(everything.copy(area = SyncArea.Business)), SyncArea.Business) as SyncDecodeResult.Ok).file

        assertEquals(file.items.toSet(), bees.items.toSet())
        assertEquals(SyncFixtures.businessFile.items.toSet(), business.items.toSet())
        assertEquals(SyncFixtures.booking.meta.id, SyncFixtures.bookingReceipt.parentId)
        assertEquals(SyncFixtures.sale.meta.id, SyncFixtures.saleLine.parentId)
        assertEquals(SyncFixtures.stockItem.meta.id, SyncFixtures.stockBooking.parentId)
    }

    @Test
    fun `BU-16 SY-07 a business file is damaged in any other folder, and any other file in the business folder`() {
        val business = SyncFileCodec.encode(SyncFixtures.businessFile)

        assertEquals(SyncDecodeResult.Damaged("file of another area"), SyncFileCodec.decode(business, SyncArea.Bees))
        assertEquals(SyncDecodeResult.Damaged("file of another area"), SyncFileCodec.decode(business, SyncFixtures.personFile.area))
        assertEquals(SyncDecodeResult.Damaged("file of another area"), SyncFileCodec.decode(SyncFileCodec.encode(file), SyncArea.Business))
    }

    @Test
    fun `CB-08 format 22 holds the combs and boxes after the colony formations, and no comb fields on inspections and templates`() {
        val root = json(SyncFileCodec.encode(file))

        val record = root["combChanges"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf(
                "colonyId", "hiveId", "date", "combsChange", "foundationChange", "broodCombsChange", "foodCombsChange", "droneFramesChange",
                "honeySupersChange", "droneBroodCut", "personId", "notes",
            ),
            record.keys.toList().drop(5),
        )
        assertEquals(listOf("null", "2", "1", "1", "true"), listOf("combsChange", "foundationChange", "droneFramesChange", "honeySupersChange", "droneBroodCut").map { record[it].toString() })
        assertEquals(listOf("colonyFormations", "combChanges"), root.keys.toList().dropLast(1).takeLast(2))
        assertFalse("combsChange" in root["inspections"]!!.jsonArray.single().jsonObject)
        assertTrue(root["templates"]!!.jsonArray.none { "foundationChange" in it.jsonObject })
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `CB-08 a file of format 21 turns the combs of each inspection into a record of its own and drops those of the templates`() {
        val read = (SyncFileCodec.decode(example(21)) as SyncDecodeResult.Ok).file
        val records = read.items.filterIsInstance<SyncItem.Live>().map { it.record }
        val inspection = SyncFixtures.inspection

        val made = records.filterIsInstance<CombChange>().single()
        assertEquals(
            CombChange(
                RecordMeta(CombChange.idFromInspection(inspection.meta.id), 1, inspection.meta.updatedAt, inspection.meta.updatedBy, null),
                inspection.colonyId, inspection.hiveId, inspection.date, CombChanges(foundation = 2, broodCombs = -1),
                droneBroodCut = false, personId = inspection.personId, notes = null,
            ),
            made,
        )
        assertEquals(inspection, records.filterIsInstance<Inspection>().single())
        assertEquals(SyncFixtures.inspectionTemplate, records.filterIsInstance<Template>().single { it.meta.id == SyncFixtures.inspectionTemplate.meta.id })
    }

    @Test
    fun `FD-15 format 26 holds the feedings after the combs and boxes, and a feeding template with its fields`() {
        val root = json(SyncFileCodec.encode(file))

        val record = root["feedings"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf("colonyId", "hiveId", "date", "feed", "unit", "product", "amountMilli", "personId", "notes"),
            record.keys.toList().drop(5),
        )
        assertEquals(
            listOf("\"SYRUP_3_2\"", "\"LITRE\"", "\"Apiinvert\"", "5000"),
            listOf("feed", "unit", "product", "amountMilli").map { record[it].toString() },
        )
        assertEquals(listOf("combChanges", "feedings"), root.keys.toList().takeLast(2))
        val template = root["templates"]!!.jsonArray.map { it.jsonObject }.single { it["kind"].toString() == "\"FEEDING\"" }
        assertEquals(listOf("\"FONDANT\"", "null", "\"Apifonda\"", "2000"), listOf("feed", "unit", "product", "amountMilli").map { template[it].toString() })
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `FD-15 a file of format 25 is read without feedings and feeding templates, and its templates keep their values`() {
        val read = (SyncFileCodec.decode(example(25)) as SyncDecodeResult.Ok).file
        val records = read.items.filterIsInstance<SyncItem.Live>().map { it.record }

        assertTrue(records.none { it is Feeding })
        assertTrue(records.filterIsInstance<Template>().none { it.content is TemplateContent.Feeding })
        assertEquals(SyncFixtures.treatmentTemplate, records.filterIsInstance<Template>().single { it.meta.id == SyncFixtures.treatmentTemplate.meta.id })
        assertEquals(SyncFixtures.combChange, records.filterIsInstance<CombChange>().single())
    }

    @Test
    fun `FD-15 a year file of format 25 without feedings is read as having none`() {
        val area = SyncArea.BeesYear(2020)
        val old = LocalDate.of(2020, 5, 5)
        val items = listOf(SyncItem.Live(SyncFixtures.inspection.copy(date = old)))
        val text = SyncFileCodec.encode(SyncFile(file.writtenAt, file.writtenBy, emptyMap(), items, area))
        val format25 = text.replace("\"formatVersion\":29", "\"formatVersion\":25").replace(",\"feedings\":[]", "")

        assertEquals(items, (SyncFileCodec.decode(format25, area) as SyncDecodeResult.Ok).file.items)
    }

    @Test
    fun `CA-17 format 27 holds the events after the tasks, with every field of the data model`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals(listOf("tasks", "calendarEvents"), root.keys.toList().dropWhile { it != "tasks" }.take(2))
        val events = root["calendarEvents"]!!.jsonArray.map { it.jsonObject }
        assertEquals(
            listOf("title", "startDate", "endDate", "startTime", "apiaryId", "colonyId", "notes"),
            events.first().keys.toList().drop(5),
        )
        val meeting = events.single { it["title"].toString() == "\"Vereinsversammlung\"" }
        assertEquals(listOf("\"2027-03-12\"", "null", "\"20:00\"", "null"), listOf("startDate", "endDate", "startTime", "colonyId").map { meeting[it].toString() })
        val migration = events.single { it["title"].toString() == "\"Wanderung\"" }
        assertEquals(listOf("\"2027-06-30\"", "null"), listOf("endDate", "startTime").map { migration[it].toString() })
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `CA-17 a file of format 26 is read as having no events`() {
        val read = (SyncFileCodec.decode(example(26)) as SyncDecodeResult.Ok).file
        val records = read.items.filterIsInstance<SyncItem.Live>().map { it.record }

        assertTrue(records.none { it is CalendarEvent })
        assertEquals(SyncFixtures.feeding, records.filterIsInstance<Feeding>().single())
    }

    @Test
    fun `CA-17 SY-22 a year file of format 26 without events is read, and events are no kind of a year file`() {
        val area = SyncArea.BeesYear(2020)
        val old = LocalDate.of(2020, 5, 5)
        val items = listOf(SyncItem.Live(SyncFixtures.inspection.copy(date = old)))
        val text = SyncFileCodec.encode(SyncFile(file.writtenAt, file.writtenBy, emptyMap(), items, area))

        assertTrue("calendarEvents" !in json(text))
        assertEquals(items, (SyncFileCodec.decode(text.replace("\"formatVersion\":29", "\"formatVersion\":26"), area) as SyncDecodeResult.Ok).file.items)
    }

    @Test
    fun `CA-16 events belong to the beekeeping file, which both views sync, and to no business or person file`() {
        assertFalse(RecordKind.CALENDAR_EVENT.business)
        assertFalse(RecordKind.CALENDAR_EVENT.personal)
        val business = SyncFileCodec.encode(SyncFixtures.businessFile)

        assertFalse("calendarEvents" in business)
    }

    @Test
    fun `RS-21 format 28 holds stations, series and mating nucs after the events, with every field of the data model`() {
        val root = json(SyncFileCodec.encode(file))

        assertEquals(
            listOf("calendarEvents", "matingStations", "rearingSeries", "rearingCells", "ownHiveTypes"),
            root.keys.toList().dropWhile { it != "calendarEvents" }.take(5),
        )
        val station = root["matingStations"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf(
                "name", "number", "droneColony", "droneLine", "seasonStart", "seasonEnd", "openings", "openingDates", "meetingPoint", "feeCents",
                "wardenName", "wardenPhone", "notes",
            ),
            station.keys.toList().drop(5),
        )
        assertEquals(
            "[{\"weekday\":6,\"from\":\"07:00\",\"to\":\"09:00\"},{\"weekday\":3,\"from\":\"18:00\",\"to\":\"19:30\"}]",
            station["openings"].toString(),
        )
        assertEquals("[{\"date\":\"2027-06-03\",\"from\":\"17:00\",\"to\":\"18:30\"}]", station["openingDates"].toString())
        val series = root["rearingSeries"]!!.jsonArray.single().jsonObject
        assertEquals(
            listOf(
                "name", "graftDate", "breederQueenId", "breederText", "starterColonyId", "finisherColonyId", "grafted", "accepted", "capped", "hatched",
                "laying", "steps", "matingStationId", "matingStationName", "droneColony", "cancelledDate", "notes",
            ),
            series.keys.toList().drop(5),
        )
        val steps = series["steps"]!!.jsonArray.map { it.jsonObject }
        assertEquals(RearingStep.entries.map { "\"${it.code}\"" }, steps.map { it["step"].toString() })
        assertEquals("{\"step\":\"TO_STATION\",\"day\":16,\"on\":true}", steps.single { it["step"].toString() == "\"TO_STATION\"" }.toString())
        assertEquals(
            listOf("seriesId", "hiveId", "label", "givenDate", "outcome", "queenId"),
            root["rearingCells"]!!.jsonArray.single().jsonObject.keys.toList().drop(5),
        )
        assertEquals(file, (SyncFileCodec.decode(SyncFileCodec.encode(file)) as SyncDecodeResult.Ok).file)
    }

    @Test
    fun `RS-21 format 28 gives tasks their series and step, and queens and colony formations their series, after their last field`() {
        val root = json(SyncFileCodec.encode(file))
        fun record(array: String, id: java.util.UUID) = root[array]!!.jsonArray.map { it.jsonObject }.single { it["id"].toString() == "\"$id\"" }

        val task = record("tasks", SyncFixtures.rearingTask.meta.id)
        assertEquals(listOf("containerId", "rearingSeriesId", "rearingStep"), task.keys.toList().takeLast(3))
        assertEquals("\"STARTER_PREPARE\"", task["rearingStep"].toString())
        assertEquals(listOf("notes", "rearingSeriesId"), record("queens", SyncFixtures.rearedQueen.meta.id).keys.toList().takeLast(2))
        assertEquals(listOf("notes", "rearingSeriesId"), record("colonyFormations", SyncFixtures.cellFormation.meta.id).keys.toList().takeLast(2))
        assertEquals("null", record("tasks", SyncFixtures.task.meta.id)["rearingStep"].toString())
    }

    @Test
    fun `RS-21 a file of format 27 is read without stations, series and mating nucs, and nothing names a series`() {
        val read = (SyncFileCodec.decode(example(27)) as SyncDecodeResult.Ok).file
        val records = read.items.filterIsInstance<SyncItem.Live>().map { it.record }

        assertTrue(records.none { it is MatingStation || it is RearingSeries || it is RearingCell })
        assertTrue(records.filterIsInstance<Task>().all { it.rearingSeriesId == null && it.rearingStep == null })
        assertTrue(records.filterIsInstance<Queen>().all { it.rearingSeriesId == null })
        assertEquals(SyncFixtures.colonyFormation, records.filterIsInstance<ColonyFormation>().single())
        assertEquals(SyncFixtures.calendarEvent, records.filterIsInstance<CalendarEvent>().first { it.meta.id == SyncFixtures.calendarEvent.meta.id })
    }

    @Test
    fun `RS-21 SY-22 series, mating nucs and stations belong to the beekeeping file, not to a year, person or business file`() {
        listOf(RecordKind.MATING_STATION, RecordKind.REARING_SERIES, RecordKind.REARING_CELL).forEach {
            assertFalse(it.business)
            assertFalse(it.personal)
            assertFalse(it in YearSplit.KINDS)
        }
        val business = SyncFileCodec.encode(SyncFixtures.businessFile)

        assertFalse("rearingSeries" in business || "matingStations" in business || "rearingCells" in business)
    }

    @Test
    fun `RS-21 a mating nuc is deleted with its series`() {
        assertEquals(SyncFixtures.rearingSeries.meta.id, SyncFixtures.rearingCell.parentId)
        assertNull(SyncFixtures.rearingSeries.parentId)
        assertNull(SyncFixtures.matingStation.parentId)
    }
}
