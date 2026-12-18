package de.oswaldpitscheider.hivedirector.core.model.sync

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.util.UUID

/** Stored notices ↔ JSON, kept in the device-local settings (SY-20). Never part of the sync file. */
object SyncNoticeCodec {

    fun encode(notices: SyncNotices): String = JsonObject(
        mapOf(
            "unread" to JsonPrimitive(notices.unread),
            "notices" to JsonArray(notices.notices.map(::encode)),
        ),
    ).toString()

    /** Stored by an older or newer app version and not readable: the notices are dropped, not the app. */
    fun decode(text: String): SyncNotices = try {
        val root = Json.parseToJsonElement(text).jsonObject
        SyncNotices(
            notices = root.getValue("notices").jsonArray.map { decode(it.jsonObject) },
            unread = root.getValue("unread").jsonPrimitive.boolean,
        )
    } catch (_: RuntimeException) {
        // Includes SerializationException, missing keys, unknown types and bad dates.
        SyncNotices.NONE
    }

    private fun encode(notice: SyncNotice): JsonObject {
        val fields = linkedMapOf<String, JsonElement>("type" to JsonPrimitive(typeOf(notice)))
        when (notice) {
            is SyncNotice.DeletionCancelled -> {
                fields["subject"] = encode(notice.subject)
                fields["restored"] = JsonPrimitive(notice.restored)
            }
            is SyncNotice.ChangeLostToDeletion -> fields["subject"] = encode(notice.subject)
            is SyncNotice.ChangeOverwritten -> fields["subject"] = encode(notice.subject)
            is SyncNotice.DuplicateHiveNumber -> {
                fields["number"] = JsonPrimitive(notice.number)
                fields["hives"] = JsonArray(notice.hives.map(::encode))
            }
            is SyncNotice.TwoOpenPlacements -> fields["subject"] = encode(notice.subject)
            is SyncNotice.PlacementsOverlap -> fields["subject"] = encode(notice.subject)
            is SyncNotice.TwoOpenStays -> fields["subject"] = encode(notice.subject)
            is SyncNotice.StaysOverlap -> fields["subject"] = encode(notice.subject)
            is SyncNotice.HiveWithTwoTypes -> fields["subject"] = encode(notice.subject)
            is SyncNotice.OpenPlacementInDeletedHive -> fields["subject"] = encode(notice.colony)
            is SyncNotice.HiddenRecord -> fields["subject"] = encode(notice.subject)
            is SyncNotice.ConflictCopiesMerged -> fields["count"] = JsonPrimitive(notice.count)
            is SyncNotice.ConflictCopiesSkipped -> fields["count"] = JsonPrimitive(notice.count)
            SyncNotice.LongTimeNoSync, SyncNotice.VerifyFailed, SyncNotice.ClockWrong -> Unit
        }
        return JsonObject(fields)
    }

    /** The stored name of a notice, written out because R8 renames the classes (ADR 0111). */
    private fun typeOf(notice: SyncNotice): String = when (notice) {
        is SyncNotice.DeletionCancelled -> "DeletionCancelled"
        is SyncNotice.ChangeLostToDeletion -> "ChangeLostToDeletion"
        is SyncNotice.ChangeOverwritten -> "ChangeOverwritten"
        is SyncNotice.DuplicateHiveNumber -> "DuplicateHiveNumber"
        is SyncNotice.TwoOpenPlacements -> "TwoOpenPlacements"
        is SyncNotice.PlacementsOverlap -> "PlacementsOverlap"
        is SyncNotice.TwoOpenStays -> "TwoOpenStays"
        is SyncNotice.StaysOverlap -> "StaysOverlap"
        is SyncNotice.HiveWithTwoTypes -> "HiveWithTwoTypes"
        is SyncNotice.OpenPlacementInDeletedHive -> "OpenPlacementInDeletedHive"
        is SyncNotice.HiddenRecord -> "HiddenRecord"
        is SyncNotice.ConflictCopiesMerged -> "ConflictCopiesMerged"
        is SyncNotice.ConflictCopiesSkipped -> "ConflictCopiesSkipped"
        SyncNotice.LongTimeNoSync -> "LongTimeNoSync"
        SyncNotice.VerifyFailed -> "VerifyFailed"
        SyncNotice.ClockWrong -> "ClockWrong"
    }

    private fun decode(o: JsonObject): SyncNotice {
        fun subject() = decodeSubject(o.getValue("subject").jsonObject)
        return when (val type = o.getValue("type").jsonPrimitive.content) {
            "DeletionCancelled" -> SyncNotice.DeletionCancelled(subject(), o.getValue("restored").jsonPrimitive.int)
            "ChangeLostToDeletion" -> SyncNotice.ChangeLostToDeletion(subject())
            "ChangeOverwritten" -> SyncNotice.ChangeOverwritten(subject())
            "DuplicateHiveNumber" -> SyncNotice.DuplicateHiveNumber(
                o.getValue("number").jsonPrimitive.content,
                o.getValue("hives").jsonArray.map { decodeSubject(it.jsonObject) },
            )
            "TwoOpenPlacements" -> SyncNotice.TwoOpenPlacements(subject())
            "PlacementsOverlap" -> SyncNotice.PlacementsOverlap(subject())
            "TwoOpenStays" -> SyncNotice.TwoOpenStays(subject())
            "StaysOverlap" -> SyncNotice.StaysOverlap(subject())
            "HiveWithTwoTypes" -> SyncNotice.HiveWithTwoTypes(subject())
            "OpenPlacementInDeletedHive" -> SyncNotice.OpenPlacementInDeletedHive(subject())
            "HiddenRecord" -> SyncNotice.HiddenRecord(subject())
            "ConflictCopiesMerged" -> SyncNotice.ConflictCopiesMerged(o.getValue("count").jsonPrimitive.int)
            "ConflictCopiesSkipped" -> SyncNotice.ConflictCopiesSkipped(o.getValue("count").jsonPrimitive.int)
            "LongTimeNoSync" -> SyncNotice.LongTimeNoSync
            "VerifyFailed" -> SyncNotice.VerifyFailed
            "ClockWrong" -> SyncNotice.ClockWrong
            else -> throw IllegalArgumentException("Unknown notice type '$type'")
        }
    }

    private fun encode(subject: RecordSubject) = JsonObject(
        mapOf(
            "kind" to JsonPrimitive(subject.kind.name),
            "id" to JsonPrimitive(subject.id.toString()),
            "name" to (subject.name?.let(::JsonPrimitive) ?: JsonNull),
            "date" to (subject.date?.toString()?.let(::JsonPrimitive) ?: JsonNull),
        ),
    )

    private fun decodeSubject(o: JsonObject): RecordSubject {
        fun text(key: String) = (o.getValue(key) as? JsonPrimitive)?.takeIf { it.isString }?.content
        return RecordSubject(
            kind = RecordKind.valueOf(o.getValue("kind").jsonPrimitive.content),
            id = UUID.fromString(o.getValue("id").jsonPrimitive.content),
            name = text("name"),
            date = text("date")?.let(LocalDate::parse),
        )
    }
}
