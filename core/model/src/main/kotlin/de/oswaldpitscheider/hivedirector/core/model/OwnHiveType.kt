package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** A hive type defined by the operation, in addition to the predefined [HiveType]s (HT-04, ADR 0042). */
data class OwnHiveType(
    override val meta: RecordMeta,
    val name: String,
    /** HT-10: the label colour (QR-37). */
    val colour: LabelColour = LabelColour.TEAL,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 20
    }
}
