package de.oswaldpitscheider.hivedirector.core.model.sync.codec

import de.oswaldpitscheider.hivedirector.core.model.LabelSize
import de.oswaldpitscheider.hivedirector.core.model.StableCode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int

// The values of the sync file. Every key must be present; null only where the field is optional.

private val instantFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

internal fun String?.json(): JsonElement = this?.let(::JsonPrimitive) ?: JsonNull

/** Format 7 (HT-13): a label size as two fields, both null for none. */
internal fun LabelSize?.json(): List<Pair<String, JsonElement>> =
    listOf("labelWidthMm" to this?.widthMm.json(), "labelHeightMm" to this?.heightMm.json())

internal fun JsonObject.labelSize(): LabelSize? {
    val width = intOrNull("labelWidthMm") ?: return null
    return intOrNull("labelHeightMm")?.let { LabelSize(width, it) }
}
internal fun UUID?.json(): JsonElement = this?.toString().json()
internal fun Instant?.json(): JsonElement = this?.let(instantFormat::format).json()
internal fun LocalDate?.json(): JsonElement = this?.toString().json()
internal fun StableCode?.json(): JsonElement = this?.code.json()
internal fun Int?.json(): JsonElement = this?.let(::JsonPrimitive) ?: JsonNull
internal fun Boolean?.json(): JsonElement = this?.let(::JsonPrimitive) ?: JsonNull

/** The value of [key], or null for JSON null. A missing key is an error. */
internal fun JsonObject.primitiveOrNull(key: String): JsonPrimitive? {
    val element = getValue(key)
    return if (element is JsonNull) null else element as JsonPrimitive
}

internal fun JsonObject.stringOrNull(key: String): String? =
    primitiveOrNull(key)?.also { require(it.isString) { "$key must be a string" } }?.content

internal fun JsonObject.string(key: String): String = requireNotNull(stringOrNull(key)) { "$key is missing" }

internal fun JsonObject.numberOrNull(key: String): JsonPrimitive? =
    primitiveOrNull(key)?.also { require(!it.isString) { "$key must not be a string" } }

internal fun JsonObject.intOrNull(key: String): Int? = numberOrNull(key)?.int
internal fun JsonObject.int(key: String): Int = requireNotNull(intOrNull(key)) { "$key is missing" }
internal fun JsonObject.doubleOrNull(key: String): Double? = numberOrNull(key)?.double
internal fun JsonObject.booleanOrNull(key: String): Boolean? = numberOrNull(key)?.boolean
internal fun JsonObject.boolean(key: String): Boolean = requireNotNull(booleanOrNull(key)) { "$key is missing" }
internal fun JsonObject.uuidOrNull(key: String): UUID? = stringOrNull(key)?.let(UUID::fromString)
internal fun JsonObject.uuid(key: String): UUID = UUID.fromString(string(key))
internal fun JsonObject.instantOrNull(key: String): Instant? = stringOrNull(key)?.let(Instant::parse)
internal fun JsonObject.instant(key: String): Instant = Instant.parse(string(key))
internal fun JsonObject.dateOrNull(key: String): LocalDate? = stringOrNull(key)?.let(LocalDate::parse)
internal fun JsonObject.date(key: String): LocalDate = LocalDate.parse(string(key))

internal fun <E> JsonObject.codeOrNull(key: String, fromCode: (String) -> E?): E? =
    stringOrNull(key)?.let { requireNotNull(fromCode(it)) { "Unknown code '$it' in $key" } }

internal fun <E> JsonObject.code(key: String, fromCode: (String) -> E?): E =
    requireNotNull(codeOrNull(key, fromCode)) { "$key is missing" }
