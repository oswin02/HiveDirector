package de.oswaldpitscheider.hivedirector.core.model

import java.util.UUID

/** The kind of a [Template] (TP-01). It does not change after the template is saved. */
enum class TemplateKind(override val code: String) : StableCode {
    TREATMENT("TREATMENT"),
    TASK("TASK"),
    INSPECTION("INSPECTION"),

    /** FD-12 */
    FEEDING("FEEDING"),
    ;

    companion object {
        fun fromCode(code: String): TemplateKind? = stableCodeOf<TemplateKind>(code)
    }
}

/**
 * A prepared treatment, task, inspection or feeding (TP-01, FD-12). Records made from it are ordinary records and do not refer to it
 * (TP-05). Its [content] holds only the fields of its kind.
 */
data class Template(
    override val meta: RecordMeta,
    val name: String,
    /** Order in the template list and of the quick actions; equal positions are sorted by name. */
    val position: Int,
    /** TP-10: shown as a button on the colony detail. */
    val quickAction: Boolean,
    val content: TemplateContent,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    val kind: TemplateKind get() = content.kind

    /** TP-11: a record can be saved at once; a treatment without withdrawal days needs them first. */
    val complete: Boolean get() = (content as? TemplateContent.Treatment)?.let { it.withdrawalDays != null } ?: true

    companion object {
        const val NAME_MAX_LENGTH = 40
        val LENGTH_DAYS = 1..60
        val DUE_IN_DAYS = 0..365
    }
}

/** The fields of a [Template] by its kind (TP-02 to TP-04). */
sealed interface TemplateContent {
    val kind: TemplateKind
    val notes: String?

    /** TP-02. [withdrawalDays] are entered by the beekeeper from the product label, never suggested (ADR 0043). */
    data class Treatment(
        val product: String,
        val dose: String? = null,
        /** Empty means one day. */
        val lengthDays: Int? = null,
        val withdrawalDays: Int? = null,
        override val notes: String? = null,
    ) : TemplateContent {
        override val kind: TemplateKind get() = TemplateKind.TREATMENT
    }

    /** TP-03. */
    data class Task(
        val title: String,
        val dueInDays: Int = 0,
        /** Soft reference: the person in charge. */
        val personId: UUID? = null,
        override val notes: String? = null,
    ) : TemplateContent {
        override val kind: TemplateKind get() = TemplateKind.TASK
    }

    /** TP-04: any of the values of an inspection, at least one of them or the notes. */
    data class Inspection(
        val strength: Scale1to5? = null,
        val broodFrames: Int? = null,
        val eggsSeen: Boolean? = null,
        val openBroodSeen: Boolean? = null,
        val cappedBroodSeen: Boolean? = null,
        val queenSeen: Boolean? = null,
        val queenCells: QueenCells? = null,
        val queenlessSuspected: Boolean? = null,
        val foodStores: Scale1to5? = null,
        override val notes: String? = null,
        /** BT-03: the breeding traits of BT-01. */
        val gentleness: TraitScore? = null,
        val calmness: TraitScore? = null,
        val swarmTendency: TraitScore? = null,
    ) : TemplateContent {
        override val kind: TemplateKind get() = TemplateKind.INSPECTION
    }

    /** FD-12: the feed, for [FeedKind.OTHER] its unit, the product and the amount of a feeding. */
    data class Feeding(
        val feed: FeedKind,
        /** FD-02: only kept for [FeedKind.OTHER]. */
        val unit: FeedUnit? = null,
        val product: String? = null,
        val amountMilli: Int? = null,
        override val notes: String? = null,
    ) : TemplateContent {
        override val kind: TemplateKind get() = TemplateKind.FEEDING
    }
}
