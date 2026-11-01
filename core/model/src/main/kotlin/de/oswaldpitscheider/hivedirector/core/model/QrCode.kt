package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/**
 * Content of a hive's QR label: `HD|<hive number>|<hive UUID>` (ADR 0004).
 * The code is never stored; it is generated from the hive whenever needed.
 */
object QrCode {
    private const val PREFIX = "HD"
    private const val SEPARATOR = HiveNumber.FORBIDDEN_CHAR
    private val CANONICAL_UUID = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

    sealed interface ParseResult

    /** [hiveId] decides which hive is meant. [number] is only a human-readable check and may differ from the stored one. */
    data class Valid(val number: String, val hiveId: UUID) : ParseResult

    data object NotHiveDirectorCode : ParseResult

    fun encode(hive: Hive): String = encode(hive.number, hive.meta.id)

    /** Also for a label printed in advance, whose hive does not exist yet (QR-19, ADR 0024). */
    fun encode(number: HiveNumber, hiveId: UUID): String = listOf(PREFIX, number.value, hiveId.toString()).joinToString(SEPARATOR.toString())

    fun parse(text: String): ParseResult {
        val parts = text.split(SEPARATOR)
        if (parts.size != 3 || parts[0] != PREFIX) return NotHiveDirectorCode
        val (_, number, id) = parts
        // UUID.fromString alone also accepts short forms like "1-2-3-4-5".
        if (!CANONICAL_UUID.matches(id)) return NotHiveDirectorCode
        return Valid(number = number, hiveId = UUID.fromString(id))
    }
}
