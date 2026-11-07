package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** A hive type defined by the operation, in addition to the predefined [HiveType]s (HT-04, ADR 0042). */
data class OwnHiveType(
    override val meta: RecordMeta,
    val name: String,
    /** HT-10: the label colour (QR-37). */
    val colour: LabelColour = LabelColour.TEAL,
    /** HT-12, HV-18: honey can be removed from hives of this type. */
    val removalAllowed: Boolean = true,
    /** HV-20: the weight of a full honey comb; null while none is set. */
    val combWeight: Grams? = null,
    /** HT-14: empty only for types from before the prefix; they use the suggestion from their name. */
    val prefix: String = "",
    /** HT-13: null uses the label page of the settings. */
    val labelSize: LabelSize? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 20
    }
}
