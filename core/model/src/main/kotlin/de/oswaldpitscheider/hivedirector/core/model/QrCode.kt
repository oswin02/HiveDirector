package de.oswaldpitscheider.hivedirector.core.model

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID

/**
 * Content of a hive's QR label: the link `https://hivedirector.app/h/<hive UUID>?n=<hive number>` (QR-01,
 * ADR 0038), which opens the app from the phone's camera (QR-26). The code is never stored; it is generated from
 * the hive whenever needed.
 */
object QrCode {
    const val HOST = "hivedirector.app"

    /** The path of a hive's link; the app claims it as an Android App Link (QR-26). */
    const val PATH_PREFIX = "/h/"

    private const val SCHEME = "https://"
    private const val NUMBER = "n"
    private val CANONICAL_UUID = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

    sealed interface ParseResult

    /** [hiveId] decides which hive is meant. [number] is only a human-readable check and may differ from the stored one. */
    data class Valid(val number: String, val hiveId: UUID) : ParseResult

    data object NotHiveDirectorCode : ParseResult

    fun encode(hive: Hive): String = encode(hive.number, hive.meta.id)

    /** Also for a label printed in advance, whose hive does not exist yet (QR-19, ADR 0024). */
    fun encode(number: HiveNumber, hiveId: UUID): String = "$SCHEME$HOST$PATH_PREFIX$hiveId?$NUMBER=${percentEncode(number.value)}"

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
        val number = query.split('&').firstOrNull { it.startsWith("$NUMBER=") }?.substringAfter('=')
            ?.let(::percentDecode)?.takeIf { it.isNotEmpty() } ?: return NotHiveDirectorCode
        return Valid(number = number, hiveId = UUID.fromString(id))
    }

    // The overloads with a charset name exist on every Android version; spaces become %20, not "+".
    private fun percentEncode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    /** Null for a broken escape: such a label is simply not a HiveDirector code. */
    private fun percentDecode(value: String): String? = try {
        URLDecoder.decode(value, "UTF-8")
    } catch (_: IllegalArgumentException) {
        null
    }
}
