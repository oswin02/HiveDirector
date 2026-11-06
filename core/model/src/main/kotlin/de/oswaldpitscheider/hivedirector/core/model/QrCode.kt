package de.oswaldpitscheider.hivedirector.core.model

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID

/**
 * Content of a hive's QR label (or, with `k=c`, of a container's, QR-42): the link `https://hivedirector.app/h/<hive UUID>?n=<hive number>` (QR-01,
 * ADR 0038), for a label printed in advance with `&t=<type>` (QR-38, ADR 0048), which opens the app from the phone's camera (QR-26). The code is never stored; it is generated from
 * the hive whenever needed.
 */
object QrCode {
    const val HOST = "hivedirector.app"

    /** The path of a hive's link; the app claims it as an Android App Link (QR-26). */
    const val PATH_PREFIX = "/h/"

    private const val SCHEME = "https://"
    private const val NUMBER = "n"
    private const val TYPE = "t"
    private const val KIND = "k"
    private const val CONTAINER = "c"
    private val CANONICAL_UUID = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

    sealed interface ParseResult

    /** [hiveId] decides which hive is meant. [number] is only a human-readable check and may differ from the stored one. */
    data class Valid(val number: String, val hiveId: UUID, val type: TypeHint? = null) : ParseResult

    /** QR-42: the code of a container: [containerId] decides which container is meant, [name] is a human-readable check. */
    data class ContainerCode(val name: String, val containerId: UUID) : ParseResult

    /** QR-38: the hive type a label printed in advance carries for the first scan. */
    sealed interface TypeHint {
        data class Predefined(val type: HiveType) : TypeHint

        data class Own(val id: UUID) : TypeHint
    }

    data object NotHiveDirectorCode : ParseResult

    fun encode(hive: Hive): String = encode(hive.number, hive.meta.id)

    /** Also for a label printed in advance, whose hive does not exist yet (QR-19, ADR 0024), with its [type] (QR-38). */
    fun encode(number: HiveNumber, hiveId: UUID, type: TypeHint? = null): String {
        val typeParameter = when (type) {
            is TypeHint.Predefined -> "&$TYPE=${type.type.code}"
            is TypeHint.Own -> "&$TYPE=${type.id}"
            null -> ""
        }
        return "$SCHEME$HOST$PATH_PREFIX$hiveId?$NUMBER=${percentEncode(number.value)}$typeParameter"
    }

    /** QR-42: the link of a container, the hive link with the kind `k=c`. */
    fun encodeContainer(name: String, containerId: UUID): String =
        "$SCHEME$HOST$PATH_PREFIX$containerId?$NUMBER=${percentEncode(name)}&$KIND=$CONTAINER"

    /** QR-03: only links to a hive on [HOST]; everything else, the old `HD|…` format included, is not a code. */
    fun parse(text: String): ParseResult {
        if (!text.startsWith(SCHEME, ignoreCase = true)) return NotHiveDirectorCode
        val rest = text.substring(SCHEME.length)
        val hostEnd = rest.indexOf('/').takeIf { it >= 0 } ?: return NotHiveDirectorCode
        if (!rest.substring(0, hostEnd).equals(HOST, ignoreCase = true)) return NotHiveDirectorCode
        val (path, query) = rest.substring(hostEnd).split('?', limit = 2).let { it[0] to it.getOrNull(1).orEmpty() }
        if (!path.startsWith(PATH_PREFIX)) return NotHiveDirectorCode
        val id = path.removePrefix(PATH_PREFIX)
        // UUID.fromString alone also accepts short forms like "1-2-3-4-5".
        if (!CANONICAL_UUID.matches(id)) return NotHiveDirectorCode
        val parameters = query.split('&')
        val number = parameters.firstOrNull { it.startsWith("$NUMBER=") }?.substringAfter('=')
            ?.let(::percentDecode)?.takeIf { it.isNotEmpty() } ?: return NotHiveDirectorCode
        if (parameters.contains("$KIND=$CONTAINER")) return ContainerCode(number, UUID.fromString(id))
        val type = parameters.firstOrNull { it.startsWith("$TYPE=") }?.substringAfter('=')?.let(::typeHint)
        return Valid(number = number, hiveId = UUID.fromString(id), type = type)
    }

    /** QR-38: a predefined code or an own type's UUID; anything else is ignored, the code stays valid. */
    private fun typeHint(value: String): TypeHint? =
        HiveType.fromCode(value)?.let { TypeHint.Predefined(it) }
            ?: value.takeIf { CANONICAL_UUID.matches(it) }?.let { TypeHint.Own(UUID.fromString(it)) }

    // The overloads with a charset name exist on every Android version; spaces become %20, not "+".
    private fun percentEncode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    /** Null for a broken escape: such a label is simply not a HiveDirector code. */
    private fun percentDecode(value: String): String? = try {
        URLDecoder.decode(value, "UTF-8")
    } catch (_: IllegalArgumentException) {
        null
    }
}
