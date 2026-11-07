package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** HV-28, ADR 0062: a kind of container, such as a bucket or a barrel, with its prefix and label size. */
data class ContainerType(
    override val meta: RecordMeta,
    /** 1–20 characters; unique among the live container types, ignoring case. */
    val name: String,
    /** 1–10 characters for labels of containers in advance (QR-53). */
    val prefix: String,
    /** Null: the label page of the settings (HT-13). */
    val labelSize: LabelSize? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        const val NAME_MAX_LENGTH = 20
    }
}
