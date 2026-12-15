package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.AREA_BEES
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.AREA_BUSINESS
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.AREA_PERSON
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.SyncFileUpgrades
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.decodeItem
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.encodeItem
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.instant
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.instantOrNull
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.json
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.stringOrNull
import de.oswaldpitscheider.hivedirector.core.model.sync.codec.uuidOrNull
import java.util.UUID
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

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
    const val FORMAT_VERSION = 29

    /** The oldest version that is still read. */
    private const val OLDEST_READ = 2

    private val json = Json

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
            val current = (version until FORMAT_VERSION).fold(root) { content, from -> SyncFileUpgrades.steps.getValue(from)(content) }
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
}
