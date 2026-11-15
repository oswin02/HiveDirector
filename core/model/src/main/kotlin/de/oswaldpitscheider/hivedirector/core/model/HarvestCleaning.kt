package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/** HQ-13: what was cleaned in the extraction room, after the HACCP-Betriebsheft of the Qualitätszeichen. */
enum class CleaningItem(override val code: String) : StableCode {
    ROOM("ROOM"),
    /** Extractor, tools (uncapping tub, buckets, sieves, aids), work surfaces and sinks, storage tanks. */
    EQUIPMENT("EQUIPMENT"),
    /** The floor plates for the combs. */
    FLOOR_PLATES("FLOOR_PLATES"),
    /** Jars used again. */
    JARS("JARS"),
    LIQUEFIER("LIQUEFIER"),
    OTHER("OTHER"),
    ;

    companion object {
        fun fromCode(code: String): CleaningItem? = stableCodeOf<CleaningItem>(code)

        /** The codes of [items] as one text, in the order of the enum. */
        fun join(items: Set<CleaningItem>): String = entries.filter { it in items }.joinToString(",") { it.code }

        /** The items of a text made by [join]; codes this version does not know are ignored. */
        fun parse(text: String): Set<CleaningItem> = text.split(',').mapNotNull { fromCode(it.trim()) }.toSet()
    }
}

/** HQ-13: what was checked in the extraction room. */
enum class CleaningCheck(override val code: String) : StableCode {
    /** Disposable towels and soap dispenser. */
    TOWELS_SOAP("TOWELS_SOAP"),
    WASTE_BIN("WASTE_BIN"),
    /** The equipment was checked for rust. */
    RUST("RUST"),
    LIDS("LIDS"),
    ;

    companion object {
        fun fromCode(code: String): CleaningCheck? = stableCodeOf<CleaningCheck>(code)

        fun join(checks: Set<CleaningCheck>): String = entries.filter { it in checks }.joinToString(",") { it.code }

        fun parse(text: String): Set<CleaningCheck> = text.split(',').mapNotNull { fromCode(it.trim()) }.toSet()
    }
}

/** HQ-13, ADR 0074: a cleaning or check of the extraction room and its equipment. It belongs to no batch. */
data class HarvestCleaning(
    override val meta: RecordMeta,
    val date: LocalDate,
    val cleaned: Set<CleaningItem>,
    val checked: Set<CleaningCheck>,
    /** Required when something was cleaned. */
    val agent: String?,
    /** WA-02: who cleaned. */
    val personId: UUID?,
    val notes: String? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null
}
