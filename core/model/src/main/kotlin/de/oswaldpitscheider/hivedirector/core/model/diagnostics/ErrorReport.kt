package de.oswaldpitscheider.hivedirector.core.model.diagnostics

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** The phone the report is made on (ER-01). */
data class ReportDevice(val appVersion: String, val android: String, val phone: String)

/** The text of the error report, in English whatever the app's language (ER-01, ER-05, ER-08). */
object ErrorReport {
    const val FILE_NAME = "hivedirector-error-report.txt"
    const val ADDRESS = "hivedirector@proton.me"

    private val created = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    private val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    fun text(content: ErrorLogContent, device: ReportDevice, now: Instant, zone: ZoneId): String = buildString {
        fun time(at: Instant) = stamp.format(at.atZone(zone))
        appendLine("HiveDirector error report")
        appendLine("Created: ${created.format(now.atZone(zone))} (${zone.id})")
        appendLine("App version: ${device.appVersion}")
        appendLine("Android: ${device.android}")
        appendLine("Phone: ${device.phone}")
        appendLine("Send to: $ADDRESS")
        appendLine()
        appendLine("Errors (${content.errors.size})")
        content.errors.forEach { error ->
            appendLine("${time(error.at)}  ${error.area.label}  ${error.appVersion}")
            appendLine("  " + listOfNotNull(error.kind, error.message).joinToString(": "))
            error.stackTrace.lines().filter { it.isNotEmpty() }.forEach { appendLine("  $it") }
        }
        appendLine()
        appendLine("Steps before (last ${ErrorLogContent.MAX_STEPS})")
        content.trail.forEach { appendLine("${time(it.at)}  ${it.action}") }
    }
}

/** The log file ↔ JSON. An unreadable file gives an empty log (ER-04). */
object ErrorLogCodec {
    fun encode(content: ErrorLogContent): String = JsonObject(
        mapOf(
            "errors" to JsonArray(
                content.errors.map {
                    JsonObject(
                        mapOf(
                            "at" to JsonPrimitive(it.at.toString()),
                            "appVersion" to JsonPrimitive(it.appVersion),
                            "area" to JsonPrimitive(it.area.name),
                            "kind" to JsonPrimitive(it.kind),
                            "message" to (it.message?.let(::JsonPrimitive) ?: JsonNull),
                            "stackTrace" to JsonPrimitive(it.stackTrace),
                        ),
                    )
                },
            ),
            "trail" to JsonArray(
                content.trail.map { JsonObject(mapOf("at" to JsonPrimitive(it.at.toString()), "action" to JsonPrimitive(it.action))) },
            ),
        ),
    ).toString()

    fun decode(text: String): ErrorLogContent = try {
        val root = Json.parseToJsonElement(text).jsonObject
        ErrorLogContent(
            errors = root.getValue("errors").jsonArray.map { element ->
                val o = element.jsonObject
                fun text(key: String) = o.getValue(key).jsonPrimitive.content
                ErrorEntry(
                    at = Instant.parse(text("at")),
                    appVersion = text("appVersion"),
                    area = ErrorArea.valueOf(text("area")),
                    kind = text("kind"),
                    message = o.getValue("message").jsonPrimitive.contentOrNull,
                    stackTrace = text("stackTrace"),
                )
            },
            trail = root.getValue("trail").jsonArray.map { element ->
                val o = element.jsonObject
                TrailEntry(Instant.parse(o.getValue("at").jsonPrimitive.content), o.getValue("action").jsonPrimitive.content)
            },
        )
    } catch (_: RuntimeException) {
        // Includes SerializationException, missing keys, unknown areas and bad times.
        ErrorLogContent.EMPTY
    }
}
