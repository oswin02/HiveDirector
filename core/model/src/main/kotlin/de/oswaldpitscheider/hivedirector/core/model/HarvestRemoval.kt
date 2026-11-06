package de.oswaldpitscheider.hivedirector.core.model

import java.time.LocalDate
import java.util.UUID

/**
 * HV-12, ADR 0055: honey taken from a colony before the extraction, in full combs of the honey chamber or in kg the
 * beekeeper weighed.
 */
data class HarvestRemoval(
    override val meta: RecordMeta,
    /** Soft reference to the colony. */
    val colonyId: UUID,
    val date: LocalDate,
    /** Full combs of the honey chamber (HV-16); null when the amount was entered in kg. */
    val combs: Int? = null,
    /** The amount entered in kg, or the estimate from [combs]; null without both (HV-17). */
    val amount: Grams? = null,
    /** True when [amount] was entered, false when it is an estimate. */
    val amountEntered: Boolean = false,
    /** HV-23: free text. */
    val honeyType: String? = null,
    /** WA-02: who took the honey. */
    val personId: UUID? = null,
    /** Soft reference to the extraction the removal went into (HV-22); null while it is open. */
    val extractionId: UUID? = null,
) : SyncedRecord {
    override val parentId: UUID? get() = null

    companion object {
        val COMBS: IntRange = 1..99
    }
}
