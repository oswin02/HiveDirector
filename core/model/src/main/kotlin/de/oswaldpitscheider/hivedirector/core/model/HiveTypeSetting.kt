package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/**
 * HT-11, ADR 0056: what the beekeeper changed about a predefined [HiveType]; a null field keeps the default of the
 * type. One record per type, with the same id on every phone, so that changes made on two phones merge.
 */
data class HiveTypeSetting(
    override val meta: RecordMeta,
    val code: HiveType,
    /** 1–20 characters; null shows the name in the app's language (HT-12). */
    val name: String? = null,
    val colour: LabelColour? = null,
    /** Null: honey can be removed, except from the nucleus box and the mating nuc (HT-12). */
    val removalAllowed: Boolean? = null,
    /** HV-20: the weight of a full honey comb; null while none is set. */
    val combWeight: Grams? = null,
    /** HT-14: null keeps the default prefix of the type. */
    val prefix: String? = null,
    /** HT-13: null uses the label page of the settings. */
    val labelSize: LabelSize? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        /** The id of the record of [type], derived from its code so that every phone writes the same record. */
        fun idOf(type: HiveType): UUID = UUID.nameUUIDFromBytes("hivedirector:hive-type:${type.code}".toByteArray())
    }
}
